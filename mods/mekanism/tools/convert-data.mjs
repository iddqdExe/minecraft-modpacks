// Из mods/mekanism. Генерируем данные Fabric отдельно от неизменённого снимка.
import { existsSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { parseArgs } from 'node:util';

const chemicalInput = new Set(['mekanism:activating', 'mekanism:centrifuging', 'mekanism:crystallizing']);
const fluidInput = new Set(['mekanism:evaporating', 'mekanism:separating']);
const operations = new Map([
  ['neoforge:or', 'compound'], ['neoforge:compound', 'compound'],
  ['neoforge:and', 'intersection'], ['neoforge:intersection', 'intersection'],
  ['neoforge:difference', 'difference']
]);

function ingredient(value, kind) {
  if (Array.isArray(value)) return value.map(child => ingredient(child, kind));
  if (typeof value === 'string') return value;
  const type = value['neoforge:ingredient_type'] ?? value.type;
  const operation = operations.get(type);
  if (!operation) {
    if (type?.startsWith('neoforge:')) throw new Error('Неизвестный тип ингредиента ' + type);
    return value;
  }
  const combine = child => ingredient(child, kind);
  if (operation === 'difference') {
    if (kind === 'fluid') throw new Error('Вычитание не представимо через HolderSet<Fluid>');
    const args = { base: combine(value.base), subtracted: combine(value.subtracted) };
    return kind === 'chemical' ? { type: 'mekanism:difference', ...args }
      : { 'fabric:type': 'fabric:difference', ...args };
  }
  const entries = value.children ?? value.ingredients ?? value.values;
  if (!Array.isArray(entries) || !entries.length) throw new Error('Нет дочерних ингредиентов у ' + type);
  const children = entries.map(combine);
  if (kind === 'chemical') return { type: 'mekanism:' + operation, children };
  if (kind === 'fluid') {
    // HolderSet поддерживает один тег либо список ID. Не разворачиваем теги до загрузки мира.
    if (children.length === 1) return children[0];
    const ids = children.flat();
    if (operation === 'compound' && ids.every(id => typeof id === 'string' && !id.startsWith('#'))) {
      return [...new Set(ids)];
    }
    throw new Error('Составное условие не представимо через HolderSet<Fluid>');
  }
  return { 'fabric:type': operation === 'compound' ? 'fabric:any' : 'fabric:all', ingredients: children };
}

function recipeInputs(recipe) {
  const item = value => ingredient(value, 'item');
  if (recipe.key) for (const key of Object.keys(recipe.key)) recipe.key[key] = item(recipe.key[key]);
  if (recipe.ingredients) recipe.ingredients = recipe.ingredients.map(item);
  if (recipe.ingredient) recipe.ingredient = item(recipe.ingredient);
  // Имя "input" используется всеми тремя типами. Формат вывода и компоненты не трогаем.
  for (const [slot, stack] of Object.entries(recipe)) {
    if (!stack?.ingredient || !/^(?:input|(?:item|main|extra|chemical|fluid|left|right)_input)$/.test(slot)) continue;
    let kind = 'item';
    if (slot === 'fluid_input' || (slot === 'input' && fluidInput.has(recipe.type))) kind = 'fluid';
    if (['chemical_input', 'left_input', 'right_input'].includes(slot)
      || (slot === 'input' && chemicalInput.has(recipe.type))) kind = 'chemical';
    stack.ingredient = ingredient(stack.ingredient, kind);
  }
}

// Условия загрузки и наборы предметов используют одно имя neoforge:or, но разные кодеки.
function condition(expr) {
  switch (expr.type) {
    case 'neoforge:true': return { condition: 'fabric:true' };
    case 'neoforge:false': return { condition: 'fabric:false' };
    case 'neoforge:and': case 'neoforge:or':
      return { condition: expr.type === 'neoforge:and' ? 'fabric:and' : 'fabric:or',
        values: expr.values.map(condition) };
    case 'neoforge:not': return { condition: 'fabric:not', value: condition(expr.value) };
    case 'neoforge:mod_loaded': return { condition: 'fabric:all_mods_loaded', values: [expr.modid] };
    case 'neoforge:item_exists':
      return { condition: 'fabric:registry_contains', registry: 'minecraft:item', values: [expr.item] };
    case 'neoforge:tag_empty':
      return { condition: 'fabric:not', value: {
        condition: 'fabric:tags_populated', registry: expr.registry ?? 'minecraft:item', values: [expr.tag]
      } };
    default: throw new Error('Неизвестное условие загрузки ' + expr.type);
  }
}

/** Путь от корня ресурсов. Неизменённые файлы сохраняют исходные байты, включая пробелы и переводы строк. */
export function convertData(path, sourceText) {
  if (path === 'assets/mekanism/lang/ru_ru.json') {
    const translations = JSON.parse(sourceText);
    const overlay = JSON.parse(readFileSync(new URL('./infuser-lang/ru_ru.json', import.meta.url), 'utf8'));
    for (const [key, value] of Object.entries(overlay)) {
      if (!key.startsWith('tag.item.') || !value) throw new Error('Недопустимый перевод ' + key);
      translations[key] ??= value;
    }
    return JSON.stringify(translations, null, 2) + '\n';
  }
  if (!path.endsWith('.json') || !sourceText.includes('"neoforge:')) return sourceText;
  const parts = path.replaceAll('\\', '/');
  if (!/(^|\/)data\/[^/]+\//.test(parts)) return sourceText;
  try {
    const json = JSON.parse(sourceText);
    const before = JSON.stringify(json);
    if (json['neoforge:conditions']) {
      const converted = json['neoforge:conditions'].map(condition);
      json['fabric:load_conditions'] = [...(json['fabric:load_conditions'] ?? []), ...converted];
      delete json['neoforge:conditions'];
    }
    if (/(^|\/)data\/[^/]+\/recipe\//.test(parts)) recipeInputs(json);
    if (JSON.stringify(json) === before) return sourceText;
    return JSON.stringify(json, null, 2) + (sourceText.endsWith('\n') ? '\n' : '');
  } catch (error) {
    throw new Error(path + ' — ' + error.message, { cause: error });
  }
}

/** Только ядро, без наложений *-compat, настроек NeoForge в META-INF и клиентских моделей. */
export function* dataFiles(reference) {
  const seen = new Set();
  for (const folder of ['src/main/resources', 'src/datagen/generated/mekanism']) {
    const root = join(reference, folder, 'data');
    if (!existsSync(root)) continue;
    const entries = readdirSync(root, { recursive: true, withFileTypes: true })
      .filter(entry => entry.isFile())
      .map(entry => relative(root, join(entry.parentPath, entry.name)).replaceAll('\\', '/')).sort();
    for (const name of entries) {
      const path = 'data/' + name;
      if (seen.has(path)) throw new Error('Два источника для ' + path);
      seen.add(path);
      yield { path, file: join(root, name) };
    }
  }
  if (!seen.size) throw new Error('Не найдены данные ядра в ' + reference);
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const { values: { reference, output } } = parseArgs({
    options: { reference: { type: 'string', default: 'original' }, output: { type: 'string' } }
  });
  if (!output) throw new Error('Укажите --output для сгенерированных ресурсов');
  const target = relative(resolve('build'), resolve(output));
  if (!target || target.startsWith('..') || resolve(output) === resolve(reference)) {
    throw new Error('Выберите отдельный каталог под build');
  }
  let files = 0, converted = 0;
  for (const { path, file } of dataFiles(reference)) {
    const original = readFileSync(file);
    const bytes = path.endsWith('.json') ? Buffer.from(convertData(path, original.toString())) : original;
    const destination = join(output, path);
    mkdirSync(dirname(destination), { recursive: true });
    writeFileSync(destination, bytes);
    if (!bytes.equals(original)) converted++;
    files++;
  }
  const lang = 'assets/mekanism/lang/ru_ru.json';
  mkdirSync(dirname(join(output, lang)), { recursive: true });
  writeFileSync(join(output, lang), convertData(lang, readFileSync(join(reference, 'src/main/resources', lang), 'utf8')));
  console.log({ files, converted });
}

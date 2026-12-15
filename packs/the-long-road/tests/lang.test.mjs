import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';
import { chapters } from './book-data.mjs';

const core = fileURLToPath(new URL('../../../mods/sbs-core/', import.meta.url));
const resources = join(core, 'src/main/resources');
const assets = join(resources, 'assets');
const lang = (ns, locale) => join(assets, ns, 'lang', locale + '.json');
const json = path => JSON.parse(readFileSync(path, 'utf8'));
const mods = process.env.TLR_MODS;
const original = process.env.TLR_AETHER_SOURCE;

// По умолчанию id Fabric совпадает с пространством имён.
const smithing = {
  jar: 'Smithing-Progression-', nested: 'META-INF/jars/smithing-progression-26.3.jar', id: 'smithing_progression',
};
const create = { jar: 'create-fly-', id: 'create' };
const sources = {
  sbs_core: {},
  sbs_core_enderite: {},
  sbs_core_navigation: {},
  corerpg_quests: { jar: 'corerpg_quests-fabric-', allow: ['X', 'Y', 'Z'] },
  smithing_progression: { ...smithing, allow: ['Smithing Progression'] },
  unbreakable_smithing: smithing,
  primity: { jar: 'primity-', allow: ['Primity'] }, // Название мода и его вкладки.
  ignity: { jar: 'ignity-' },
  dnt: { jar: 'dungeons-and-taverns-', id: 'mr_dungeons_andtaverns' },
  assortedchests: { jar: 'assortedchests-fabric-' },
  assortedlevelupgrades: { jar: 'assortedlevelupgrades-fabric-' },
  assortedlib: { jar: 'assortedlib-fabric-' },
  jade: {
    jar: 'Jade-',
    // Названия мода и тем, оси координат и служебные данные языка.
    allow: ['Jade', 'One Probe', 'Create', 'X {0} Y {1} Z {2} ', '{lang:[ru_ru],nameClasses:{}}'],
  },
  jei: {
    jar: 'jei-',
    // Обозначения клавиш и сочетаний на разных платформах.
    allow: ['SHIFT', 'CTRL', 'CMD', 'ALT', 'Command', 'Cmd', 'SHIFT + %s', 'CTRL + %s', 'CMD + %s', 'ALT + %s'],
  },
  create: { ...create, allow: ['Create', 'Ctrl', 'Shift', 'killtps', '> %1$s x%2$s', ' >| %1$s'] },
  flywheel: create,
  ponder: { ...create, allow: ['Ponder', 'Ctrl +'] },
  stellarity: {
    jar: 'Stellarity-',
    // Авторы картин, названия записи и сервисов, счётчики ингредиентов.
    allow: ['Stellarity', 'Modrinth', 'Discord', '4x', '8x', 'ZUN - Fires of Hokkai',
      'Cohara', 'Kohara', 'Bush', 'Opliz', 'Alligator', 'DocBrown2010641'],
  },
  punchy: {
    jar: 'punchy-',
    // Названия модов и сервиса, многоточие, оси и имена полей профиля в строке отладки.
    allow: ['Punchy!', 'Punchy', 'Punchy Moves', 'Discord', '💬 Discord 💬 ', '...', 'X', 'Y', 'Z',
      'offX', 'offY', 'offZ', 'rotX', 'rotY', 'rotZ', 'scale', 'pivotX', 'pivotY', 'pivotZ'],
  },
  entity_model_features: { jar: 'entity_model_features-' },
  entity_texture_features: {
    jar: 'entity_texture_features-',
    // Названия модов в списке плащей и предупреждениях уже есть в ru_ru самого ETF.
    allow: ['ETF', 'OptiFine', 'Enhanced Block Entities', 'Figura', 'Quark'],
  },
  mvs: { jar: 'MoogsVoyagerStructures-', allow: ["Moog's Voyager Structures", 'Ko-fi', 'CurseForge', 'Modrinth'] },
  endrem: { jar: 'endrem-fabric-', allow: ['End Remastered', /^§7§o§khttps:\/\/www\.youtube\.com\/watch\?v=[\w-]+$/] },
  enderitemod: { jar: 'enderitemod-fabric-' },
  polymorph_plus: { jar: 'polymorph_plus-fabric-' },
  'fabric-convention-tags-v2': { jar: 'fabric-api-', nested: 'META-INF/jars/fabric-convention-tags-v2-' },
  sodium: { jar: 'sodium-fabric-' },
  tectonic: { jar: 'tectonic-' },
  // В Tectonic и Lithostitched одна версия Apollib (1.2.4). Fabric Loader загружает одну копию.
  apollib: { jar: 'tectonic-', nested: 'META-INF/jars/apollib-' },
  reliable_remover: { jar: 'reliable_remover-', allow: ['Reliable Remover'] }, // Название мода в управлении.
  reliable_recipes: { jar: 'reliable_recipes-' },
  // Названия мода и социальной сети.
  lambdynlights: { jar: 'lambdynamiclights-', allow: ['LambDynamicLights', 'Bluesky'] },
  dynamic_fps: { jar: 'dynamic-fps-', nested: 'META-INF/jars/dynamic-fps-', id: 'dynamic_fps_common' },
  appleskin: { jar: 'appleskin-fabric-' },
  notenoughanimations: { jar: 'notenoughanimations-fabric-' },
  mezz_config: { jar: 'mezz_config-' },
  // Названия мода и библиотеки в заголовках окон.
  moogs_structures: { jar: 'MoogsStructureLib-', allow: ["Moog's Structures", "Moog's Structure Lib"] },
  entityculling: { jar: 'entityculling-fabric-', allow: ['EntityCulling'] }, // Название мода.
  // В Entity Culling и Not Enough Animations один и тот же TRender 1.0.18.
  // Fabric Loader загружает одну копию. Trender — название библиотеки в интерфейсе.
  trender: { jar: 'entityculling-fabric-', nested: 'META-INF/jars/TRender-', allow: ['Trender'] },
  modmenu: {
    jar: 'modmenu-',
    // Названия мода, игры, платформы и сервисов в списке ссылок.
    allow: ['Mod Menu', 'Minecraft', 'Java', 'Bluesky', 'Buy Me a Coffee', 'Coindrop', 'Crowdin', 'CurseForge',
      'Discord', 'Flattr', 'GitHub Sponsors', 'Ko-fi', 'Liberapay', 'Mastodon', 'Modrinth', 'Open Collective',
      'Patreon', 'PayPal', 'Reddit', 'Twitch', 'YouTube'],
  },
  // Словарь Placeholder API 3.2.0 в Mod Menu совпадает со словарём отдельного мода.
  placeholderapi: { jar: 'placeholder-api-', id: 'placeholder-api' },
  'fabric-mod-protocol-api-v1': {
    jar: 'fabric-api-', nested: 'META-INF/jars/fabric-mod-protocol-api-v1-',
    allow: ['Fabric API'], // Название обязательного мода.
  },
  'fabric-registry-sync-v0': { jar: 'fabric-api-', nested: 'META-INF/jars/fabric-registry-sync-v0-' },
  'fabric-data-attachment-api-v1': { jar: 'fabric-api-', nested: 'META-INF/jars/fabric-data-attachment-api-v1-' },
  terralith: { jar: 'Terralith_' },
  // Название мода и кнопки его меню, формат архива и графический API.
  aetherium: { jar: 'aetherium-', allow: ['Aetherium', 'Aetherium...', 'Zip', 'Vulkan'] },
  cristellib: { jar: 'cristellib-fabric-' },
  globalpacks: { jar: 'globalpacks-fabric-' },
  betteradvancements: { jar: 'BetterAdvancements-', allow: [' — '] }, // Разделитель частей заголовка.
  // В русском словаре мода совпадают с оригиналом только сочетания клавиш.
  'cloth-config2': {
    jar: 'cloth-config-fabric-', id: 'cloth-config', noOverrides: true,
    allow: ['Alt + %s', 'Ctrl + %s', 'Shift + %s'],
  },
  // В библиотеке нашего порта Powah сохранены единицы энергии, объёма и температуры.
  lollipop: {
    jar: 'powah-fabric-', id: 'powah', noOverrides: true,
    allow: ['%s FE', '%s FE/%s mb', '%s FE/t', '%s/%s FE', '%s mB', '%s mb/t', '%s/%s mB', '%s C'],
  },

  // Порт читает оригинальные ресурсы Aether II, в том числе вложенный Nitrogen.
  aether_ii: { jar: 'aether_ii-fabric-', original: true, allow: ['The Aether II', 'Aether II', 'Aether', '???', '%sx%s'] },
  nitrogen_internals: { jar: 'nitrogen_internals-fabric-', original: true, nested: 'META-INF/jarjar/nitrogen_internals-' },
  cumulus_menus: { jar: 'cumulus_menus-fabric-', allow: ['Minecraft', 'Q', 'W'] },
  oritech: {
    jar: 'oritech-fabric-',
    allow: ['Oritech', 'NBT', 'K', 'M', 'B', '🥣: +%s', '🔌: %s', '%d/%d RF', '%d RF', '⌛ %s%% ', '⚡ %s%% ',
      '🛞 %s su/t', '🔋 %d RF '],
  },
  powah: { jar: 'powah-fabric-', allow: ['Powah'] },
  mekanism: {
    jar: 'mekanism-fabric-',
    // В настройках сохраняем название MekaSuit, как и в игровых строках.
    allow: ['Mekanism', 'MekaSuit', 'QIO', 'NeoForge', 'Ctrl+C, Ctrl+V', 'FE', 'ID: %1$s', 'RGB:', 'RGBA:',
      'STP', 'C', 'F', 'K', 'R', '%1$s mB', '%1$s/mB', '%1$s/t', '%1$s: %2$s mB', '%1$s x %2$s x %3$s',
      '%1$sx%1$s', '%1$s mB/t', '%1$s (%2$s mB)', '%1$s / %2$s mB', '- %1$s: x%2$s'],
  },
  mekanismgenerators: { jar: 'mekanism-generators-' },
  // Разделитель пути и кнопки добавления, перемещения и удаления элементов списка.
  forgeconfigapiport: { jar: 'ForgeConfigAPIPort-', allow: ['>', '+', '⏶', '⏷', '❌'] },
};

// Согласованные 15.12.2026 исправления готовых переводов. Указываем обе формы,
// чтобы при исправлении исходного мода обнаружить и убрать лишнее переопределение.
const corrections = {
  lambdynlights: {
    // Название режима служит и подписью перехода из узкого меню Sodium.
    'lambdynlights.option.mode': ['Динамическое освещение', 'Динамич. свет'],
  },
  entity_texture_features: {
    // В главном меню ETF длинные подписи уходят за края кнопок.
    'config.entity_features.per_entity_settings': ['Настройки для каждой сущности', 'Настройки сущностей'],
    'config.entity_features.undo': ['Отменить изменения', 'Отменить'],
  },
  oritech: {
    // «Сборка» — процесс. В достижении тот же блок назван ассемблером.
    'block.oritech.assembler': ['Сборка', 'Сборщик'],
    'advancements.oritech.assembler.description': [/ассемблер/i, /сборщик/i],
    // Машина рубит деревья. Название материала здесь вводит в заблуждение.
    'block.oritech.tree_cutter': ['Деревянный резак', 'Станок для рубки'],
    'item.oritech.jetpack': ['Реактивный Ранец', 'Реактивный ранец'], // лишняя заглавная
  },
  mekanism: {
    // Название блока и заголовок его окна должны совпадать с книгой.
    'block.mekanism.qio_dashboard': ['QIO Панель', 'Панель QIO'],
    'container.mekanism.qio_dashboard': ['QIO Панель', 'Панель QIO'],
    // пустая подпись в готовом переводе
    'configuration.mekanism.general.misc.upgrade_multiplier': ['', 'Макс. множитель улучшений'],
  },
  mekanismgenerators: {
    // Подписи настроек в стиле ядра. В заголовке generators.toml авторы указали модуль Tools.
    'mekanismgenerators.configuration.section.mekanism.generator.storage.toml.title': ['Mekanism: Generators - Конфигурация хранилища', 'Mekanism: Генераторы — настройки хранилищ'],
    'mekanismgenerators.configuration.section.mekanism.generators.gear.toml': ['Настройка снаряжения', 'Настройки снаряжения'],
    'mekanismgenerators.configuration.section.mekanism.generators.gear.toml.title': ['Mekanism: Генераторы - Конфигурация снаряжения', 'Mekanism: Генераторы — настройки снаряжения'],
    'mekanismgenerators.configuration.section.mekanism.generators.toml': ['Общая конфигурация', 'Общие настройки'],
    'mekanismgenerators.configuration.section.mekanism.generators.toml.title': ['Mekanism: Tools - Общая конфигурация', 'Mekanism: Генераторы — общие настройки'],
    'mekanismgenerators.configuration.title': ['Mekanism: Настройка генераторов', 'Настройки Mekanism: Генераторы'],
  },
};

function checkCorrections(ns, data, index) {
  for (const [key, variants] of Object.entries(corrections[ns] ?? {})) {
    const expected = variants[index];
    if (expected instanceof RegExp) assert.match(data[key], expected, key);
    else assert.equal(data[key], expected, key);
  }
}

function allowed(value, source) {
  // Числа и чистые шаблоны, например «%1$s: %2$s» или «%d / %d».
  const plain = value.replace(/%(?:\d+\$)?[sdf]|%%/g, '');
  return (/[\d%]/.test(value) && /^[\d\s.,:;!?+\-—/()[\]#%×<>≥≤]*$/.test(plain))
    || source.allow?.some(rule => typeof rule === 'string' ? rule === value : rule.test(value));
}

function translation(ns, source) {
  const raw = readFileSync(lang(ns, 'ru_ru'), 'utf8');
  const data = JSON.parse(raw);
  assert.ok(data && typeof data === 'object' && !Array.isArray(data) && Object.keys(data).length, ns);
  // Сканируем все строки целиком, чтобы двоеточие в тексте или экранированная кавычка
  // не стали ложным ключом. JSON.parse сам по себе молча затирает дубли.
  const seen = new Set();
  for (const [, token, colon] of raw.matchAll(/("(?:[^"\\]|\\.)*")(\s*:)?/g)) {
    if (!colon) continue;
    const key = JSON.parse(token);
    assert.ok(!seen.has(key), 'Дубль ключа ' + key);
    seen.add(key);
  }
  for (const [key, value] of Object.entries(data)) {
    assert.ok(typeof value === 'string' && value.trim(), 'Пустое значение или не строка: ' + key);
    assert.ok(/[А-Яа-яЁё]/.test(value) || allowed(value, source), key + ' без кириллицы: ' + value);
  }
  checkCorrections(ns, data, 1);
  return data;
}

const unzip = (...args) => execFileSync('unzip', args, { maxBuffer: 1 << 27 });
const entries = jar => unzip('-Z1', jar).toString().split(/\r?\n/);

function readEntry(jar, path) {
  let raw = unzip('-p', jar, path).toString().replace(/^\uFEFF/, '');
  if (path === 'fabric.mod.json') {
    // У EMF и ETF в description есть сырые переносы строк. Экранируем управляющие
    // символы только внутри строк метаданных, словари разбираем строго.
    raw = raw.replace(/"(?:[^"\\]|\\.)*"/g, token =>
      token.replace(/[\x00-\x1f]/g, char => JSON.stringify(char).slice(1, -1)));
  }
  return JSON.parse(raw);
}

function single(files, prefix) {
  const matches = files.filter(path => path.startsWith(prefix) && path.endsWith('.jar'));
  assert.equal(matches.length, 1, 'Нужен один jar ' + prefix + ', найдены: ' + matches.join(', '));
  return matches[0];
}

function dictionaries(ns, source, t) {
  if (!source.jar) return { en: json(lang(ns, 'en_us')), ru: {} };
  const mod = join(mods, single(readdirSync(mods), source.jar));
  let jar = source.original ? original : mod;
  if (source.nested) {
    const entry = single(entries(jar), source.nested);
    const build = join(core, 'build');
    mkdirSync(build, { recursive: true });
    const temp = mkdtempSync(join(build, 'lang-'));
    t.after(() => rmSync(temp, { recursive: true, force: true }));
    const bytes = unzip('-p', jar, entry);
    jar = join(temp, 'nested.jar');
    writeFileSync(jar, bytes);
  }
  assert.equal(readEntry(source.original ? mod : jar, 'fabric.mod.json').id, source.id ?? ns);
  const dir = 'assets/' + ns + '/lang/';
  return {
    en: readEntry(jar, dir + 'en_us.json'),
    ru: entries(jar).includes(dir + 'ru_ru.json') ? readEntry(jar, dir + 'ru_ru.json') : {},
  };
}

const tokens = value => (value.match(/%%|%(?:\d+\$)?(?:\d+)?(?:\.\d+)?[sdf]|§./g) ?? []).sort();

const tasks = chapters.flatMap(ch => ch.quests.flatMap(q => q.tasks))
  .filter(task => task.type === 'item' && !task.item.startsWith('minecraft:'));

function checkBook(ns, translations) {
  for (const task of tasks) {
    const [mod, id] = task.item.split(':');
    if (mod !== ns) continue;
    const name = translations['item.' + ns + '.' + id] ?? translations['block.' + ns + '.' + id];
    assert.ok(name, 'Нет имени для ' + task.item);
    assert.equal(task.title, name + (task.count > 1 ? ' ×' + task.count : ''), task.id + ' ' + task.item);
  }
}

function coverage(ns, ours, { en, ru }, source) {
  checkCorrections(ns, ru, 0);
  checkBook(ns, { ...ru, ...ours });
  const missing = [];
  for (const [key, text] of Object.entries(en)) {
    // Create дополняет описания инструментов схемы пустыми строками-разделителями.
    if (key.startsWith('create.schematic.tool.') && text === '') continue;
    // В окне подтверждения ETF три пустые строки зарезервированы под длинные переводы.
    if (text === '' && /^config\.entity_texture_features\.skin_editor\.overlays\.(?:-2|-1|0)_extra_space_for_other_lang$/.test(key)) continue;
    if (Object.hasOwn(ours, key)) continue;
    if (!Object.hasOwn(ru, key) || (ru[key] === text && /[a-z]/i.test(text) && !allowed(text, source))) {
      missing.push(key);
    }
  }
  assert.deepEqual(missing, [], 'Нет перевода: ' + missing.join(', '));
  for (const [key, value] of Object.entries(ours)) {
    assert.ok(Object.hasOwn(en, key), 'Нет в en_us: ' + key);
    assert.ok(!Object.hasOwn(ru, key) || ru[key] === en[key] || Object.hasOwn(corrections[ns] ?? {}, key), 'Уже переведено модом: ' + key);
    assert.deepEqual(tokens(value), tokens(en[key]), 'Подстановки и коды: ' + key);
    assert.equal(value.split('\n').length, en[key].split('\n').length, 'Переносы: ' + key);
  }
}

test('SBS Core: все русские словари зарегистрированы и загружаются после исходных модов', () => {
  // В 0.169 ModPackResourcesUtil передаёт сортировщику сначала id из списка, затем id владельца.
  const before = json(join(resources, 'fabric.mod.json')).custom['fabric:resource_load_order'].before;
  assert.ok(Array.isArray(before));
  for (const { item } of tasks) assert.ok(Object.hasOwn(sources, item.split(':')[0]), item);
  for (const ns of readdirSync(assets)) {
    if (existsSync(lang(ns, 'ru_ru'))) assert.ok(Object.hasOwn(sources, ns), 'Добавьте в таблицу: ' + ns);
  }
  for (const [ns, source] of Object.entries(sources)) {
    if (source.noOverrides) assert.ok(!existsSync(lang(ns, 'ru_ru')), 'Не нужен словарь SBS Core: ' + ns);
    if (source.jar) assert.ok(before.includes(source.id ?? ns), 'Нет порядка загрузки для ' + ns);
  }
});

for (const [ns, source] of Object.entries(sources)) {
  // При noOverrides достаточно перевода самого мода. Его покрытие проверяем наравне с прочими.
  if (!source.noOverrides) test(ns + ': русский словарь', () => translation(ns, source));
  // Без локальных jar регистрируем только проверки, которым хватает файлов репозитория.
  if (source.jar && !mods) continue;
  test(ns + ': покрытие и формат', t => {
    if (source.original) assert.ok(original, 'Укажите TLR_AETHER_SOURCE вместе с TLR_MODS');
    const ours = source.noOverrides ? {} : json(lang(ns, 'ru_ru'));
    coverage(ns, ours, dictionaries(ns, source, t), source);
  });
}

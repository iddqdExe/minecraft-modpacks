// Из mods/mekanism. Без флагов достаточно локального дерева Git и Node 22.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join, relative } from 'node:path';
import { parseArgs } from 'node:util';
import { convertData } from './convert-data.mjs';

const { values: { reference, write, legacy, converted } } = parseArgs({
  options: {
    reference: { type: 'string' }, write: { type: 'boolean' },
    legacy: { type: 'boolean' }, converted: { type: 'string' }
  }
});
const sha = bytes => createHash('sha256').update(bytes).digest('hex');
const read = path => readFileSync(path, 'utf8');
const revision = '376915142d5d18596127dcb0a3e1f656e1b26e17';
const tree = 'ce826b608fb4f5a6f2965b8f4b85242eeaaaf5f5';
assert.equal(read('upstream/REVISION').trim(), 'https://github.com/mekanism/Mekanism/commit/' + revision);

if (legacy) verifyLegacy();
else verifyPort();

// --full-tree исключает зависимость от префикса mods/mekanism. Читаем бинарные файлы по длине,
// без разбиения по строкам или преобразования Git-фильтрами при извлечении.
function snapshot() {
  const git = (args, input) => execFileSync('git', args, { input, windowsHide: true, maxBuffer: 64 * 1024 * 1024 });
  const files = git(['ls-tree', '-r', '-z', '--full-tree', tree]).toString().split('\0').slice(0, -1)
    .map(line => {
      const match = /^100644 blob ([\da-f]{40})\t([^\t\n]+)$/.exec(line);
      assert(match, line);
      return { oid: match[1], path: match[2] };
    });
  const batch = git(['cat-file', '--batch'], files.map(file => file.oid + '\n').join(''));
  let offset = 0;
  const hashes = new Map();
  for (const { oid, path } of files) {
    const end = batch.indexOf(10, offset);
    const [actual, type, length] = batch.toString('ascii', offset, end).split(' ');
    assert.equal(actual, oid, path);
    assert.equal(type, 'blob', path);
    offset = end + 1 + Number(length);
    assert.equal(batch[offset], 10, path);
    hashes.set(path, sha(batch.subarray(end + 1, offset)));
    offset++;
  }
  assert.equal(offset, batch.length);
  const manifest = [...hashes.keys()].sort().map(path => hashes.get(path) + '  ' + path + '\n').join('');
  assert.equal(sha(manifest), sha(readFileSync('tools/original.sha256')), 'Список SHA-256 не совпадает с деревом ' + tree);
  return hashes;
}

function identity(source) {
  const path = source.replace(/^src\/(?:datagen\/generated\/mekanism|main\/resources)\//, '');
  if (path.startsWith('META-INF/services/')) return ['service', path.slice(18), path];
  if (!/^(data|assets)\//.test(path)) {
    const java = /^src\/(.+)\/java\/(.+)\.java$/.exec(source);
    if (java) return [java[1] + '/java', java[2].replaceAll('/', '.'), '-'];
    return ['metadata', source, '-'];
  }
  const [domain, namespace, ...parts] = path.split('/');
  const kind = parts.length === 1 ? domain : parts[0] === 'tags' ? parts.splice(0, parts[1] === 'mekanism' ? 3 : 2).join('/')
    : ['mekanism', 'worldgen', 'neoforge'].includes(parts[0]) ? parts.splice(0, 2).join('/') : parts.shift();
  const id = namespace + ':' + parts.join('/').replace(/\.(json|png|ogg)$/, '');
  return [kind, id, path];
}

function verifyPort() {
  const expected = snapshot();
  const inventory = 'tools/resources.tsv';
  const lines = ['kind\tid\tsha256\tupstream_sha256\tupstream_path\tresource_path'];
  const resources = new Set();
  let patchedJava = 0, changedData = 0;
  for (const entry of readdirSync('original', { recursive: true, withFileTypes: true })) {
    if (entry.isFile()) {
      const source = relative('original', join(entry.parentPath, entry.name)).replaceAll('\\', '/');
      assert(expected.has(source), 'Неизвестное дополнение к снимку ' + source);
    }
  }
  for (const source of [...expected.keys()].sort()) {
    const originalHash = expected.get(source);
    if (reference) assert.equal(sha(readFileSync(join(reference, source))), originalHash, source);
    // В дереве Git авторов два одинаковых {} с именами, отличающимися только регистром.
    // На Windows им соответствует один файл. Идентификаторы Minecraft требуют нижнего регистра.
    const normalized = source === 'src/main/resources/assets/mekanism/lang/ry_UA.json' ? source.toLowerCase() : source;
    if (normalized !== source) {
      assert.equal(originalHash, expected.get(normalized), source);
      assert.equal(sha(readFileSync(join('original', normalized))), originalHash, normalized);
      lines.push(['lang/alias', 'mekanism:ry_ua', '-', originalHash, source, '-'].join('\t'));
      continue;
    }
    const file = readFileSync(join('original', source));
    if (source.endsWith('.java')) {
      // Правки Java видны в git diff поверх импорта, в манифесте остаётся хеш эталона.
      if (sha(file) !== originalHash) patchedJava++;
    } else assert.equal(sha(file), originalHash, source);
    const [kind, id, path] = identity(source);
    let hash = '-';
    if (path !== '-') {
      assert(!resources.has(path), 'Коллизия пути ' + path);
      resources.add(path);
      let result = file;
      if (/\.(json|mcmeta)$/.test(path)) {
        const text = convertData(path, file.toString());
        assert.equal(convertData(path, text), text, path);
        JSON.parse(text);
        result = Buffer.from(text);
      }
      hash = sha(result);
      if (path.startsWith('data/') && hash !== originalHash) changedData++;
      if (converted && (path.startsWith('data/') || path === 'assets/mekanism/lang/ru_ru.json')) assert.equal(sha(readFileSync(join(converted, path))), hash, path);
    }
    lines.push([kind, id, hash, originalHash, source, path].join('\t'));
  }
  const manifest = lines.join('\n') + '\n';
  if (write) writeFileSync(inventory, manifest);
  else assert.equal(sha(readFileSync(inventory)), sha(manifest), 'Изменились ресурсы или их происхождение');
  console.log({ revision, tree, files: expected.size, resources: resources.size, changedData, patchedJava });
}

// Режим сравнения оставленной до 3d первой реализации. Не изменяет манифест настоящего порта.
function verifyLegacy() {
  assert(!write || reference, 'Для обновления списка нужен --reference');
  const inventory = 'upstream/resources.tsv';
  const root = 'src/main/resources/';
  const sourceRoots = ['src/datagen/generated/mekanism/', 'src/main/resources/'];
  const snapshot = read('upstream/files.sha256').trimEnd().split(/\r?\n/);

  for (const row of snapshot) {
    const [hash, name] = row.split('  ');
    assert.equal(sha(readFileSync('upstream/' + name)), hash, name);
    if (reference) assert.equal(sha(readFileSync(reference + '/' + name)), hash, name);
  }

  const files = readdirSync(root, { recursive: true, withFileTypes: true })
    .filter(entry => entry.isFile())
    .map(entry => relative(root, join(entry.parentPath, entry.name)).replaceAll('\\', '/'))
    .filter(path => path !== 'fabric.mod.json').sort();
  const known = write ? [] : read(inventory).trimEnd().split('\n').slice(1);
  const result = ['kind\tid\tsha256\tupstream_sha256\tupstream_path'];
  const edits = [];
  const counts = {};
  const requireFile = path => assert(files.includes(path), 'Отсутствует ' + path);
  function checkLinks(path, json) {
    const check = (dir, id, ext) => {
      if (id?.startsWith('mekanism:')) requireFile('assets/mekanism/' + dir + '/' + id.slice(9) + ext);
    };
    if (path.includes('/items/')) check('models', json.model.model, '.json');
    if (path.includes('/blockstates/')) {
      for (const variant of Object.values(json.variants)) check('models', variant.model, '.json');
    }
    if (path.includes('/models/')) {
      check('models', json.parent, '.json');
      for (const texture of Object.values(json.textures ?? {})) check('textures', texture, '.png');
    }
    if (path.startsWith('data/mekanism/mekanism/chemical/')) check('textures', json.icon ?? 'mekanism:mek_chemical/pigment/base', '.png');
  }

  for (const [i, path] of files.entries()) {
    const [domain, namespace, ...parts] = path.split('/');
    assert(['assets', 'data'].includes(domain), path);
    const kind = parts[0] === 'tags' ? parts.splice(0, parts[1] === 'mekanism' ? 3 : 2).join('/')
      : parts[0] === 'mekanism' ? parts.splice(0, 2).join('/') : parts.shift();
    const id = namespace + ':' + parts.join('/').replace(/\.(json|png)$/, '');
    counts[kind] = (counts[kind] ?? 0) + 1;
    const bytes = readFileSync(root + path);
    const hash = sha(bytes);
    if (path.endsWith('.json') || path.endsWith('.mcmeta')) checkLinks(path, JSON.parse(bytes));
    let [, , , originalHash, source] = known[i]?.split('\t') ?? [];
    if (reference) {
      source = sourceRoots.map(prefix => prefix + path).find(file => existsSync(reference + '/' + file));
      assert(source, path);
      const original = readFileSync(reference + '/' + source);
      originalHash = sha(original);
      if (kind === 'recipe') {
        const converted = convertData(path, original.toString());
        assert.equal(bytes.toString(), converted, path);
        assert.equal(convertData(path, converted), converted, path);
      }
    }
    assert(sourceRoots.some(prefix => prefix + path === source), path);
    if (hash !== originalHash) edits.push(path);
    result.push([kind, id, hash, originalHash, source].join('\t'));
  }
  assert.deepEqual(edits, [
    'assets/mekanism/lang/en_us.json', 'assets/mekanism/lang/ru_ru.json',
    'data/mekanism/loot_table/blocks/metallurgic_infuser.json',
    'data/mekanism/recipe/chemical_conversion/carbon/from_charcoal.json',
    'data/mekanism/recipe/chemical_conversion/carbon/from_coal.json',
    'data/mekanism/recipe/chemical_conversion/fungi/from_mushrooms.json',
    'data/minecraft/tags/block/mineable/pickaxe.json'
  ]);
  const manifest = result.join('\n') + '\n';
  if (write) writeFileSync(inventory, manifest);
  else assert(sha(readFileSync(inventory)) === sha(manifest), 'Изменились ресурсы или их происхождение');
  console.log({ snapshot: snapshot.length, files: files.length, changed: edits.length, counts });
}

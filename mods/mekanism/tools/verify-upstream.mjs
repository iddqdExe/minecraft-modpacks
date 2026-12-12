// Node 22+, из mods/mekanism. Без аргументов работает без сети и архива.
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { parseArgs } from 'node:util';
import { join, relative } from 'node:path';

const { values: { reference, write } } = parseArgs({
  options: { reference: { type: 'string' }, write: { type: 'boolean' } }
});
assert(!write || reference, 'Для обновления списка нужен --reference');
const sha = bytes => createHash('sha256').update(bytes).digest('hex');
const read = path => readFileSync(path, 'utf8');
const inventory = 'upstream/resources.tsv';
const root = 'src/main/resources/';
const sourceRoots = ['src/datagen/generated/mekanism/', 'src/main/resources/'];
const snapshot = read('upstream/files.sha256').trimEnd().split(/\r?\n/);
assert.equal(read('upstream/REVISION').trim(), 'https://github.com/mekanism/Mekanism/commit/376915142d5d18596127dcb0a3e1f656e1b26e17');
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
const toFabric = text => text.replaceAll('"type": "neoforge:or"', '"fabric:type": "fabric:any"')
  .replaceAll('"values":', '"ingredients":');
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
      const converted = toFabric(original.toString());
      assert.equal(bytes.toString(), converted, path);
      assert.equal(toFabric(converted), converted, path);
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

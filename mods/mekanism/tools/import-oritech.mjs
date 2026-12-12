// Из mods/mekanism. Чтение только из зафиксированного Git-объекта, рабочее дерево Oritech не требуется.
// Без аргументов проверяет происхождение и исходные хеши. --import материализует чистую основу
// в пустом месте. После импорта правки адаптеров видны отдельным коммитом.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { parseArgs } from 'node:util';

const { values } = parseArgs({ options: { import: { type: 'boolean' } } });
const rev = 'b9c8afe0c8ded685ab4f1dedf1b810b297022cdc';
const prefix = 'mods/oritech/src/main/java/rearth/oritech/port/';
const destination = 'src/port/java/mekanism/port/';
const manifest = 'tools/oritech.tsv';
const git = (...args) => execFileSync('git', args);
const read = file => git('show', rev + ':' + file);
const sha = bytes => createHash('sha256').update(bytes).digest('hex');
const license = 'mods/oritech/LICENSE.md';
assert.equal(git('rev-parse', rev + ':' + license).toString().trim(), 'cb9b0581c0178e7f547e0482a6cecca9550aadf8');
assert.match(read(license).toString(), /^CC0 1\.0 Universal\r?$/m);
const sources = git('ls-tree', '-r', '--name-only', '--full-tree', rev).toString().split('\n')
  .filter(name => name.startsWith(prefix) && name.endsWith('.java'))
  .map(name => name.slice(prefix.length))
  .filter(name => /^(bridge|neo)\//.test(name) && !name.startsWith('neo/registries/datamaps/'));
const rows = ['commit\tlicense\toriginal_path\toriginal_sha256\tpath\timport_sha256'];
const files = new Map();
for (const name of sources) {
  const raw = read(prefix + name);
  assert.doesNotMatch(raw.toString(), /LGPL|Powah|GNU Lesser|GNU General Public License/i, name);
  const converted = raw.toString().replaceAll('rearth.oritech.port', 'mekanism.port')
    .replaceAll('"oritech"', '"mekanism"').replaceAll('Oritech 2.0', 'Mekanism').replaceAll('Oritech', 'Mekanism')
    .replace(/\r\n/g, '\n').replace(/[ \t]+$/gm, '');
  assert.doesNotMatch(converted, /rearth\.oritech|package net\.neoforged/);
  const target = destination + name;
  rows.push([rev, 'CC0-1.0', prefix + name, sha(raw), target, sha(converted)].join('\t'));
  files.set(target, converted);
}
const content = rows.join('\n') + '\n';
if (values.import) {
  for (const file of files.keys()) assert(!existsSync(file), 'Импорт не перезаписывает существующий файл ' + file);
  if (existsSync(manifest)) assert.equal(readFileSync(manifest, 'utf8'), content);
  for (const [file, code] of files) {
    mkdirSync(dirname(file), { recursive: true });
    writeFileSync(file, code, { flag: 'wx' });
  }
  writeFileSync(manifest, content);
} else {
  assert.equal(sha(readFileSync(manifest)), sha(content));
  for (const file of files.keys()) assert(existsSync(file), file);
}
console.log('Oritech CC0-1.0, ' + rev + ' — ' + files.size + ' файлов');

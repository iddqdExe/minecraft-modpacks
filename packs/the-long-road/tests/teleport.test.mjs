// node --test packs/the-long-road/tests/teleport.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';

const read = path => readFileSync(new URL('../pack/' + path, import.meta.url), 'utf8');
const sha256 = text => createHash('sha256').update(text).digest('hex');
const storage = 'config/Mekanism/machine-storage.toml';

test('В конфиге хранилищ Mekanism меняется только ёмкость стационарного телепорта', () => {
  const settings = read(storage).replace(/#.*$/gm, '').trim();
  assert.match(settings, /^teleporter[ \t]*=[ \t]*10_?000$/);
});

test('Packwiz доставляет настройку на сервер с актуальными хэшами', () => {
  const index = read('index.toml');
  const entries = index.split('[[files]]').filter(entry => entry.includes(`file = "${storage}"`));
  assert.equal(entries.length, 1, storage);
  assert.doesNotMatch(entries[0], /side = "client"|metafile = true|preserve = true/);
  assert.ok(entries[0].includes(`hash = "${sha256(read(storage))}"`));
  const [section] = read('pack.toml').split('[index]')[1].split('[');
  assert.ok(section.includes(`hash = "${sha256(index)}"`));
});

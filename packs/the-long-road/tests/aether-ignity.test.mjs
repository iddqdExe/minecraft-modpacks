// Из корня хаба — node --test packs/the-long-road/tests/aether-ignity.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const file = new URL('../pack/datapacks/sbs-core/data/ignity/tags/block/needs_igniting.json', import.meta.url);

test('Ignity сохраняет свои блоки и добавляет только печи Aether II', () => {
  const tag = JSON.parse(readFileSync(file, 'utf8'));
  assert.equal(tag.replace ?? false, false);
  assert.deepEqual(tag.values.map(entry => entry.id).sort(), [
    'aether_ii:holystone_furnace',
    'aether_ii:holystone_smoker',
  ]);
});

test('без Aether II тег розжига не требует отсутствующих блоков', () => {
  const tag = JSON.parse(readFileSync(file, 'utf8'));
  for (const entry of tag.values) assert.equal(entry.required, false, entry.id);
});

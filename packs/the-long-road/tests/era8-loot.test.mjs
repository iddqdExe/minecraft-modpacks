import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync } from 'node:fs';
import { join } from 'node:path';
import { core, layers, read } from './machinery/resources.mjs';

const layer = join(core, 'era8_bosses');
const mods = ['sbs_core', 'aether_ii', 'endrem', 'mekanism'];

test('Случайные дубли Ок отключены только в мире с действующим набором испытаний', () => {
  assert.ok(layers(mods).includes(layer));
  for (const absent of mods) {
    assert.ok(!layers(mods.filter(id => id !== absent)).includes(layer), absent);
  }
});

test('Только три дополнительные таблицы End Remastered уступают место наградам команды', () => {
  const root = join(layer, 'data');
  const targets = ['elder_guardian', 'evoker', 'wither']
    .map(name => join('endrem', 'loot_table', 'minecraft', 'entities', name + '.json'));
  const files = readdirSync(root, { recursive: true }).filter(f => f.endsWith('.json')).sort();
  assert.deepEqual(files, targets);
  for (const file of files) assert.deepEqual(read(join(root, file)), { pools: [] });
});

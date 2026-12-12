// Эпоха 6 «Энергия»: рецепты Oritech и Powah в датапаке sbs-core и конфиг Oritech против дизайна эпохи 6.
// Запуск из корня хаба: node --test packs/the-long-road/tests/era6.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const pack = path.join(here, '..', 'pack');
const data = path.join(pack, 'datapacks', 'sbs-core', 'data');
const readJson = (file) => JSON.parse(fs.readFileSync(file, 'utf8'));
const recipe = (ns, p) => readJson(path.join(data, ns, 'recipe', `${p}.json`));

const METALS = ['iron', 'gold', 'copper', 'nickel', 'platinum'];

test('сырой металл в измельчителе — 2 пыли (было 1 пыль + 3 малые)', () => {
  for (const m of METALS) {
    const r = recipe('oritech', `pulverizer/raw/${m}`);
    assert.equal(r.type, 'oritech:pulverizer', m);
    assert.deepEqual(r.itemInputs, [`#c:raw_materials/${m}`], m);
    assert.deepEqual(r.itemResults, [{ count: 2, id: `oritech:${m}_dust` }], m);
  }
});

test('блок руды (шёлковое касание) — те же 2 пыли, не больше ×2', () => {
  const inputs = {
    iron: '#minecraft:iron_ores',
    gold: '#sbs_core:overworld_gold_ores',
    copper: '#minecraft:copper_ores',
    nickel: '#c:ores/nickel',
    platinum: '#c:ores/platinum',
  };
  for (const m of METALS) {
    const r = recipe('oritech', `pulverizer/ore/${m}`);
    assert.deepEqual(r.itemInputs, [inputs[m]], m);
    assert.deepEqual(r.itemResults, [{ count: 2, id: `oritech:${m}_dust` }], m);
  }
  const tag = readJson(path.join(data, 'sbs_core', 'tags', 'item', 'overworld_gold_ores.json'));
  assert.deepEqual([...tag.values].sort(), ['minecraft:deepslate_gold_ore', 'minecraft:gold_ore']);
});

test('незерская золотая руда — 6 малых золотых пылей', () => {
  const r = recipe('sbs_core', 'pulverizer/nether_gold_ore');
  assert.equal(r.type, 'oritech:pulverizer');
  assert.deepEqual(r.itemInputs, ['minecraft:nether_gold_ore']);
  assert.deepEqual(r.itemResults, [{ count: 6, id: 'oritech:small_gold_dust' }]);
});

test('алмазная руда — 4 алмазной пыли, а не готовый алмаз', () => {
  const r = recipe('oritech', 'pulverizer/diamondore');
  assert.deepEqual(r.itemInputs, ['#minecraft:diamond_ores']);
  assert.deepEqual(r.itemResults, [{ count: 4, id: 'sbs_core:diamond_dust' }]);
});

test('древний обломок — 2 незеритового лома', () => {
  const r = recipe('sbs_core', 'pulverizer/ancient_debris');
  assert.equal(r.type, 'oritech:pulverizer');
  assert.deepEqual(r.itemInputs, ['minecraft:ancient_debris']);
  assert.deepEqual(r.itemResults, [{ count: 2, id: 'minecraft:netherite_scrap' }]);
});

test('уранинит из блока руды в сфере Powah — ×2 к кирке: 4 / 8 / 2', () => {
  const want = { uraninite_from_ore: [4, 'regular'], uraninite_from_ore_dense: [8, 'dense'], uraninite_from_ore_poor: [2, 'poor'] };
  for (const [name, [count, kind]] of Object.entries(want)) {
    const r = recipe('powah', `energizing/${name}`);
    assert.equal(r.type, 'powah:energizing', name);
    assert.deepEqual(r.ingredients, [`#c:ores/uraninite_${kind}`], name);
    assert.deepEqual(r.result, { count, id: 'powah:uraninite' }, name);
  }
});

const REMOVER = { 'fabric:load_conditions': [{ condition: 'fabric:false' }] };

test('нет пути ×6–9 через нефтезавод и литейного незерита: рецепты убраны', () => {
  for (const m of METALS) assert.deepEqual(recipe('oritech', `refinery/rawsheol/${m}`), REMOVER, m);
  assert.deepEqual(recipe('oritech', 'foundry/alloy/netherite'), REMOVER);
});

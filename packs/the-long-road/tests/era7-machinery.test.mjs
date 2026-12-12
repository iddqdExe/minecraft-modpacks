// node --test packs/the-long-road/tests/era7-machinery.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { allMods, core, layers, portRoots, recipe, resources } from './machinery/resources.mjs';

const base = ['oritech', 'powah'];
const withMek = [...base, 'mekanism'];
const original = id => recipe(id, portRoots(allMods));
const A = 'mekanism:advanced_control_circuit';
const E = 'mekanism:elite_control_circuit';
const U = 'mekanism:ultimate_control_circuit';
const casing = 'powah:dielectric_casing';
const motor = 'oritech:motor';

const entry = {
  'mekanism:metallurgic_infuser': {
    pattern: ['SFS', 'MOD', 'KFR'],
    key: { S: 'oritech:steel_ingot', F: '#c:player_workstations/furnaces', M: motor, O: '#c:ingots/osmium',
      D: casing, K: 'oritech:machine_core_3', R: '#c:dusts/redstone' },
  },
  'mekanism:steel_casing': {
    pattern: ['SGS', 'GOG', 'SDS'],
    key: { S: '#c:ingots/steel', G: '#c:glass_blocks/cheap', O: '#c:ingots/osmium', D: casing },
  },
  'mekanismgenerators:generator/heat': {
    pattern: ['IMD', 'WOW', 'CFC'],
    key: { I: '#c:ingots/iron', M: motor, D: casing, W: '#minecraft:planks', O: '#c:ingots/osmium',
      C: '#c:ingots/copper', F: '#c:player_workstations/furnaces' },
  },
};

// Номер ячейки от 0 до 8, старый ключ (пробел для добавления), новый ингредиент.
const changes = {
  'powah:crafting/reactor_starter': [1, 'l', E],
  'oritech:crafting/core4': [0, 's', A],
  'oritech:crafting/core5': [0, 's', E],
  'oritech:crafting/core6': [0, 's', U],
  'oritech:crafting/core7': [0, 's', 'mekanism:alloy_atomic'],
  'oritech:crafting/crusher': [0, ' ', A],
  'oritech:crafting/laserarm': [6, 'b', E],
  'oritech:crafting/atomicforge': [6, 'b', U],
  'oritech:crafting/destroyer': [0, 'f', E],
  'oritech:crafting/deepdrill': [6, 'b', U],
  'oritech:nuclear_reactor_controller': [1, ' ', U],
  'oritech:crafting/particlecontroller': [0, 'f', U],
  'oritech:crafting/augment/basic': [0, ' ', A],
  'oritech:crafting/augment/applicator': [0, ' ', E],
  'oritech:crafting/augment/advanced': [0, 'f', U],
  'oritech:crafting/augment/arcane': [0, 'f', U],
  'oritech:crafting/droneport': [6, 'b', U],
  'oritech:crafting/droneportalt': [6, 'b', U],
};
const crystals = {
  'powah:energizing/niotic_crystal': [A],
  'powah:energizing/spirited_crystal': [E, 'powah:crystal_niotic'],
  'powah:energizing/nitro_crystal': [U, 'powah:crystal_spirited'],
};

test('без Mekanism остаются 21 исходный рецепт и их ID, без Generators не виден тепловой генератор', () => {
  for (const id of [...Object.keys(changes), ...Object.keys(crystals)]) {
    assert.deepEqual(recipe(id, resources(base)), original(id), id);
  }
  for (const id of Object.keys(entry)) assert.throws(() => recipe(id, resources(base)), /Нет рецепта/);
  assert.throws(() => recipe('mekanismgenerators:generator/heat', resources(withMek)), /Нет рецепта/);
});

test('Fabric подключает слои машин только при наличии всех их модов', () => {
  const names = mods => layers(mods).filter(path => path.includes('era7_machinery'));
  assert.deepEqual(names(withMek), [join(core, 'era7_machinery')]);
  assert.deepEqual(names(allMods), [join(core, 'era7_machinery'), join(core, 'era7_machinery_heat')]);
  for (const missing of withMek) assert.deepEqual(names(allMods.filter(m => m !== missing)), []);
});

for (const [id, grid] of Object.entries(entry)) {
  test(id + ' требует комплектующие эпохи 6 и сохраняет выход и группу', () => {
    assert.deepEqual(recipe(id), { ...original(id), ...grid });
  });
}

for (const [id, [position, key, item]] of Object.entries(changes)) {
  test(id + ' меняет ровно одну ячейку', () => {
    const expected = original(id);
    const cells = [...expected.pattern.join('')];
    assert.equal(cells[position], key);
    cells[position] = 'M';
    expected.pattern = cells.join('').match(/.{3}/g);
    expected.key.M = item;
    assert.deepEqual(recipe(id, resources(withMek)), expected);
    assert.deepEqual(recipe(id), expected);
  });
}

for (const [id, extra] of Object.entries(crystals)) {
  test(id + ' сохраняет цену в FE и выход, в сфере хватает мест', () => {
    const expected = original(id);
    expected.ingredients.push(...extra);
    assert.ok(expected.ingredients.length <= 6);
    assert.deepEqual(recipe(id, resources(withMek)), expected);
    assert.deepEqual(recipe(id), expected);
  });
}

test('остальные варианты верстака и сферы не обходят выбранные рецепты Powah и Oritech', () => {
  const roots = resources(withMek);
  const ids = new Set();
  for (const root of roots) {
    for (const ns of base) {
      const dir = join(root, 'data', ns, 'recipe');
      if (!existsSync(dir)) continue;
      for (const path of readdirSync(dir, { recursive: true })) {
        if (path.endsWith('.json')) ids.add(ns + ':' + path.slice(0, -5).replaceAll('\\', '/'));
      }
    }
  }
  const recipes = [...ids].map(id => [id, recipe(id, roots)]).filter(([, r]) => r.result?.id);
  const machines = Object.keys(changes).filter(id => id.startsWith('oritech:'));
  const outputs = new Set(machines.map(id => original(id).result.id));
  assert.equal(outputs.size, 16);
  assert.deepEqual(recipes.filter(([, r]) => outputs.has(r.result.id)).map(([id]) => id).sort(), machines.sort());

  // Допускаем все материалы вне ступени. Внутри неё нельзя получить даже первый предмет
  // без основного рецепта (включая распаковку блоков и прямые варианты кабелей).
  for (const tier of ['niotic', 'spirited', 'nitro', 'reactor']) {
    const first = tier === 'reactor' ? 'powah:crafting/reactor_starter' : 'powah:energizing/' + tier + '_crystal';
    const inTier = item => item.startsWith('powah:') && item.includes(tier);
    for (const [id, r] of recipes) {
      if (id === first || !inTier(r.result.id)) continue;
      const items = r.key ? Object.values(r.key) : r.ingredients ?? [r.ingredient];
      assert.ok(items.some(inTier), id + ' обходит ' + first);
    }
  }
});

// Из корня хаба — node --test packs/the-long-road/tests/era7-metals.test.mjs
// Сначала датапак, затем исходные данные портов. Установленные моды и профиль игры не нужны.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readdirSync, readFileSync } from 'node:fs';

const data = new URL('../pack/datapacks/sbs-core/data/', import.meta.url);
const oritech = new URL('../../../mods/oritech/src/generated/resources/data/', import.meta.url);
const mekanism = new URL('../../../mods/mekanism/original/src/datagen/generated/mekanism/data/', import.meta.url);
const read = file => JSON.parse(readFileSync(file, 'utf8'));
function resource(root, path) {
  const override = new URL(`${path}.json`, data);
  return read(existsSync(override) ? override : new URL(`${path}.json`, root));
}
const recipe = id => resource(oritech, `oritech/recipe/${id}`);
const ores = {
  iron: '#minecraft:iron_ores',
  gold: '#sbs_core:overworld_gold_ores',
  copper: '#minecraft:copper_ores',
  nickel: '#c:ores/nickel',
  platinum: '#c:ores/platinum',
};

for (const [metal, ore] of Object.entries(ores)) {
  const get = path => recipe(`${path}/${metal}`);
  const clump = `oritech:${metal}_clump`;
  const dust = `oritech:${metal}_dust`;
  const gem = `oritech:${metal}_gem`;
  const ns = ['nickel', 'platinum'].includes(metal) ? 'oritech' : 'minecraft';
  const ingot = `${ns}:${metal}_ingot`;

  test(`${metal}: выход с 9 сырья и с 9 руд, включая модуль выхода и атомную кузню`, () => {
    const atomic = get('atomicforge/dust');
    const foundry = get('foundry/alloy/gem');
    assert.deepEqual(atomic.itemInputs, [gem, 'oritech:fluxite', 'oritech:fluxite']);
    assert.deepEqual(atomic.itemResults, [{ id: dust, count: 2 }]);
    assert.deepEqual(foundry.itemInputs, [gem, gem]);
    assert.deepEqual(foundry.itemResults, [{ id: ingot, count: 3 }]);
    const perGem = Math.max(1, atomic.itemResults[0].count, foundry.itemResults[0].count / 2);
    const modes = ['centrifuge/clump', 'centrifuge/fluid/clump', 'centrifuge/fluid/clumpacid'];
    const value = { [gem]: perGem, [dust]: 1 };
    const perClump = modes.map(mode => get(mode).itemResults.reduce((sum, { id, count = 1 }) =>
      sum + count * (value[id] ?? 0), 0));

    // FragmentForgeBlockEntity удваивает только стопки после первой, в том числе с объединённым аддоном.
    // Считаем девятыми долями: старый рецепт руды возвращал сырьё для второго прохода через кузню.
    const totals = [1, 2].flatMap(bonus => {
      const units = { [clump]: 9, [`oritech:small_${metal}_clump`]: 1 };
      return ['raw', 'ore'].map(kind => {
        const n = get(`fragment_forge/${kind}`).itemResults.reduce((sum, { id, count = 1 }, index) =>
          sum + (units[id] ?? 0) * count * (index === 0 ? 1 : bonus), 0);
        if (kind === 'raw') units[`${ns}:raw_${metal}`] = n;
        return perClump.map(amount => n * amount);
      });
    });
    assert.deepEqual(totals, Array.from({ length: 4 }, () => [18, 18, 27]));
  });

  test(`${metal}: одна стопка сгустков, только свои входы, вода и кислота расходуются отдельно`, () => {
    const platinum = metal === 'platinum';
    for (const [kind, input] of [['ore', ore], ['raw', `#c:raw_materials/${metal}`]]) {
      assert.deepEqual(get(`fragment_forge/${kind}`), {
        type: 'oritech:fragment_forge', time: platinum ? 45 : 30,
        itemInputs: [input], itemResults: [{ id: clump }],
      });
    }
    // #c:clumps/* содержит необязательный тег Create. Чужие сгустки и дроблёная руда не подходят.
    assert.deepEqual(get('centrifuge/clump'), {
      type: 'oritech:centrifuge', time: platinum ? 75 : 50, itemInputs: [clump], itemResults: [{ id: gem }],
    });
    for (const acid of [false, true]) {
      assert.deepEqual(get(acid ? 'centrifuge/fluid/clumpacid' : 'centrifuge/fluid/clump'), {
        type: 'oritech:centrifuge_fluid', time: platinum ? 112 : 75, itemInputs: [clump],
        fluidInput: { amount: 1000, ingredient: acid ? 'oritech:still_sulfuric_acid' : 'minecraft:water' },
        ...(acid && { fluidOutputs: [{ id: 'oritech:still_mineral_slurry', amount: 250 }] }),
        itemResults: [{ id: dust, count: acid ? 3 : 2 }],
      });
    }
    assert.deepEqual(get('refinery/rawsheol'), { 'fabric:load_conditions': [{ condition: 'fabric:false' }] });
  });

  test(`${metal}: плавка, повторное измельчение и упаковка не умножают металл`, () => {
    for (const form of ['dust', 'gem']) {
      for (const furnace of ['smelting', 'blasting']) {
        const r = recipe(`${metal}_ingot_from_${furnace}_${metal}_${form}`);
        assert.equal(r.ingredient, `oritech:${metal}_${form}`);
        assert.deepEqual(r.result, { id: ingot });
      }
    }
    for (const machine of ['pulverizer', 'fragment_forge']) {
      const grind = get(`${machine}/dust`);
      assert.deepEqual(grind.itemInputs, [`#c:ingots/${metal}`]);
      assert.deepEqual(grind.itemResults, [{ id: dust }]);
      const small = get(`${machine}/smalldust`);
      assert.deepEqual(small.itemInputs, [metal === 'copper' ? 'minecraft:copper_nugget' : `#c:nuggets/${metal}`]);
      assert.deepEqual(small.itemResults, [{ id: `oritech:small_${metal}_dust` }]);
    }
    for (const furnace of ['smelting', 'blasting']) {
      const r = recipe(`${metal}_nugget_from_${furnace}_small_${metal}_dust`);
      assert.equal(r.ingredient, `oritech:small_${metal}_dust`);
      assert.deepEqual(r.result, { id: `${ns}:${metal}_nugget` });
    }
    for (const form of ['clump', 'dust']) {
      const name = `${metal}_${form}`;
      const pack = recipe(`crafting/${name}_from_packing`);
      const unpack = recipe(`crafting/small_${name}_from_unpacking`);
      assert.deepEqual(pack.pattern, ['###', '###', '###']);
      assert.deepEqual(pack.key, { '#': `oritech:small_${name}` });
      assert.deepEqual(pack.result, { id: `oritech:${name}` });
      assert.deepEqual(unpack.ingredients, [pack.result.id]);
      assert.deepEqual(unpack.result, { id: pack.key['#'], count: 9 });
    }
  });
}

test('в основных рецептах Oritech и датапаке нет других источников сгустков и кристаллов этих металлов', () => {
  const files = new Set([oritech, data].flatMap(root => readdirSync(root, { recursive: true })
    .map(name => name.replaceAll('\\', '/')).filter(name => /^[^/]+\/recipe\/.+\.json$/.test(name))));
  const sources = [];
  const product = /^oritech:(small_)?(iron|gold|copper|nickel|platinum)_(clump|gem)$/;
  for (const file of files) {
    const r = resource(oritech, file.slice(0, -5));
    const results = [r.result, r.output, ...(r.itemResults ?? []), ...(r.results ?? [])];
    if (results.some(stack => product.test(stack?.id))) sources.push(file);
  }
  const expected = Object.keys(ores).flatMap(metal => [
    `fragment_forge/raw/${metal}`, `fragment_forge/ore/${metal}`, `centrifuge/clump/${metal}`,
    `crafting/${metal}_clump_from_packing`, `crafting/small_${metal}_clump_from_unpacking`,
  ]);
  assert.deepEqual(sources.sort(), expected.map(id => `oritech/recipe/${id}.json`).sort());
});

test('золото Незера не попадает в ×2–×5 даже через обмен по тегу в Oredictionificator', () => {
  // Fabric и Assorted Lib включают весь #minecraft:gold_ores. Одной замены входов машин недостаточно.
  const file = new URL('c/tags/item/ores/gold.json', data);
  const tag = existsSync(file) ? read(file) : { values: ['#minecraft:gold_ores'] };
  assert.deepEqual(tag, { replace: true, values: ['#sbs_core:overworld_gold_ores'] });
  assert.deepEqual(read(new URL('sbs_core/tags/item/overworld_gold_ores.json', data)).values.sort(),
    ['minecraft:deepslate_gold_ore', 'minecraft:gold_ore']);
  assert.deepEqual(recipe('pulverizer/ore/gold').itemInputs, [ores.gold]);
  const nether = read(new URL('sbs_core/recipe/pulverizer/nether_gold_ore.json', data));
  assert.deepEqual(nether.itemInputs, ['minecraft:nether_gold_ore']);
  assert.deepEqual(nether.itemResults, [{ id: 'oritech:small_gold_dust', count: 6 }]);
});

test('кислота доступна без сгустков и шлама, в том числе в НПЗ без модулей', () => {
  const lava = recipe('refinery/lavaalt');
  assert.deepEqual(lava.itemInputs, ['oritech:enderic_compound']);
  assert.deepEqual(lava.fluidInput, { ingredient: 'minecraft:lava', amount: 1000 });
  assert.deepEqual(recipe('pulverizer/pearl_enderic').itemResults, [{ id: 'oritech:enderic_compound', count: 8 }]);
  // RefineryBlockEntity без модулей даёт только первый из трёх выходов, с удвоением.
  assert.equal(lava.fluidOutputs.length, 3);
  assert.deepEqual(lava.fluidOutputs[0], { id: 'oritech:still_sulfuric_acid', amount: 1000 });
  assert.deepEqual(recipe('refinery/oilbase').fluidOutputs[2], { id: 'oritech:still_sulfuric_acid', amount: 250 });
});

for (const metal of ['iron', 'gold', 'copper', 'osmium', 'tin', 'lead']) {
  const get = id => resource(mekanism, `mekanism/recipe/processing/${metal}/${id}`);
  test(`Mekanism, ${metal}: ×2–×5 с руды, 12/18/24/30 с девяти сырья и его блока`, () => {
    const wash = get('slurry/clean');
    assert.deepEqual(wash.chemical_input, { amount: 1, ingredient: `mekanism:dirty_${metal}` });
    assert.deepEqual(wash.fluid_input, { amount: 5, ingredient: '#minecraft:water' });
    assert.deepEqual(wash.output, { amount: 1, id: `mekanism:clean_${metal}` });
    const crystal = get('crystal/from_slurry');
    assert.deepEqual(crystal.input, { amount: 200, ingredient: wash.output.id });
    assert.deepEqual(crystal.output, { id: `mekanism:crystal_${metal}` });
    for (const [form, tag, batches, yields] of [
      ['ore', 'ores/', [1, 1, 1, 1], [2, 3, 4, 5]],
      ['raw_ore', 'raw_materials/', [3, 1, 3, 3], [4, 2, 8, 10]],
      ['raw_block', 'storage_blocks/raw_', [1, 1, 1, 1], [12, 18, 24, 30]],
    ]) {
      for (const [i, step] of ['dust', 'clump', 'shard', 'slurry/dirty'].entries()) {
        const r = get(`${step}/from_${form}`);
        assert.deepEqual(r.item_input ?? r.input, { count: batches[i], ingredient: `#c:${tag}${metal}` });
        assert.deepEqual(r.output, i === 3
          ? { id: wash.chemical_input.ingredient, amount: yields[i] * crystal.input.amount }
          : { id: `mekanism:${step}_${metal}`, count: yields[i] });
      }
    }
    for (const [step, input, output] of [
      ['shard/from_crystal', 'crystals', 'shard'], ['clump/from_shard', 'shards', 'clump'],
      ['dirty_dust/from_clump', 'clumps', 'dirty_dust'], ['dust/from_dirty_dust', 'dirty_dusts', 'dust'],
    ]) {
      const r = get(step);
      assert.deepEqual(r.item_input ?? r.input, { count: 1, ingredient: `#mekanism:${input}/${metal}` });
      assert.deepEqual(r.output, { id: `mekanism:${output}_${metal}` });
    }
    assert.deepEqual(resource(mekanism, `mekanism/tags/item/clumps/${metal}`).values, [`mekanism:clump_${metal}`]);
    const furnace = get('ingot/from_dust_smelting');
    assert.equal(furnace.ingredient, `mekanism:dust_${metal}`);
    const ingot = metal in ores ? `minecraft:${metal}_ingot` : `mekanism:ingot_${metal}`;
    assert.deepEqual(furnace.result, { id: ingot });
  });

  test(`Mekanism, ${metal}: сборка руды и повторная добыча с Удачей III не увеличивают запас сырья`, () => {
    // ore_drops при Удаче III даёт максимум ×4. Без чар все эти руды, включая медную, дают по одному сырью.
    for (const prefix of ['', 'deepslate_']) {
      const r = get(`ore/${prefix}from_raw`);
      assert.equal(r.main_input.ingredient, `#c:raw_materials/${metal}`);
      assert.equal(r.output.id, `${metal in ores ? 'minecraft' : 'mekanism'}:${prefix}${metal}_ore`);
      // Цены обратной сборки в комбайнере остаются штатными для Mekanism.
      assert.equal(r.main_input.count, metal === 'copper' ? 20 : 8);
      assert.ok(r.main_input.count >= 4 * (r.output.count ?? 1));
    }
  });
}

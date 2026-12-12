// Из mods/mekanism. Прогон по всей закреплённой версии без загрузки Minecraft и записи файлов.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { parseArgs } from 'node:util';
import { convertData, dataFiles } from './convert-data.mjs';

const { values: { reference } } = parseArgs({ options: { reference: { type: 'string', default: 'original' } } });
const stats = { recipes: 0, advancements: 0, changed: 0, difference: 0, all: 0, any: 0 };
const examples = new Map();
for (const { path, file } of dataFiles(reference)) {
  if (!path.endsWith('.json')) continue;
  const source = readFileSync(file, 'utf8');
  const converted = convertData(path, source);
  assert.equal(convertData(path, converted), converted, path);
  const json = JSON.parse(converted);
  if (path.includes('/advancement/')) stats.advancements++;
  if (path.includes('/recipe/')) {
    stats.recipes++;
    assert(!converted.includes('"neoforge:'), path);
    if (source !== converted) {
      const expected = JSON.parse(source);
      const slot = json.item_input ? 'item_input' : 'input';
      expected[slot].ingredient = json[slot].ingredient;
      assert.deepEqual(json, expected, 'Помимо ингредиента изменилось содержимое ' + path);
      examples.set(path, json[slot].ingredient);
    }
  } else assert.equal(converted, source, path);
  if (source !== converted) stats.changed++;
  for (const [, type] of converted.matchAll(/"fabric:type": "fabric:(difference|all|any)"/g)) stats[type]++;
}
assert.deepEqual(stats, { recipes: 1968, advancements: 2063, changed: 524, difference: 272, all: 240, any: 16 });

function example(id) {
  const expr = examples.get('data/mekanism/recipe/' + id + '.json');
  assert(expr, id);
  return expr;
}
function accepts(expr, item, tags) {
  if (typeof expr === 'string') return expr === item || tags.includes(expr);
  const test = child => accepts(child, item, tags);
  if (Array.isArray(expr)) return expr.some(test);
  switch (expr['fabric:type']) {
    case 'fabric:all': return expr.ingredients.every(test);
    case 'fabric:any': return expr.ingredients.some(test);
    case 'fabric:difference': return test(expr.base) && !test(expr.subtracted);
    default: assert.fail(JSON.stringify(expr));
  }
}

const paint = example('painting/banner/black');
assert(accepts(paint, 'minecraft:red_banner', ['#mekanism:colorable/banners']));
assert(!accepts(paint, 'minecraft:black_banner', ['#mekanism:colorable/banners']));
assert(!accepts(paint, 'minecraft:red_wool', ['#mekanism:colorable/wool']));
const extract = example('pigment_extracting/wool/blue');
assert(accepts(extract, 'minecraft:blue_wool', ['#mekanism:colorable/wool', '#c:dyed/blue']));
assert(!accepts(extract, 'minecraft:red_wool', ['#mekanism:colorable/wool']));
assert(!accepts(extract, 'minecraft:blue_banner', ['#c:dyed/blue']));
const fungi = example('chemical_conversion/fungi/from_mushrooms');
assert(accepts(fungi, 'minecraft:red_mushroom', ['#c:mushrooms']));
assert(accepts(fungi, 'minecraft:warped_fungus', []));
assert(!accepts(fungi, 'minecraft:stick', []));

const path = 'data/mekanism/recipe/custom.json';
function convert(value) {
  const text = convertData(path, JSON.stringify(value));
  assert.equal(convertData(path, text), text);
  return JSON.parse(text);
}
const compound = { 'neoforge:ingredient_type': 'neoforge:compound', children: ['#c:ores', 'minecraft:coal'] };
const intersection = { type: 'neoforge:intersection', children: ['#mekanism:redstone', 'mekanism:redstone'] };
const chemical = { type: 'mekanism:difference', base: '#mekanism:carbon', subtracted: 'mekanism:redstone' };
const reaction = {
  type: 'mekanism:reaction',
  item_input: { ingredient: compound },
  chemical_input: { amount: 5, ingredient: chemical },
  fluid_input: { amount: 10, ingredient: '#minecraft:water' },
  output: { item: { id: 'mekanism:dust_sulfur', components: { 'minecraft:custom_data': compound } } }
};
const result = convert(reaction);
assert.deepEqual(result.item_input, { ingredient: { 'fabric:type': 'fabric:any', ingredients: compound.children } });
assert.deepEqual(result.chemical_input, reaction.chemical_input);
assert.deepEqual(result.fluid_input, reaction.fluid_input);
assert.deepEqual(result.output, reaction.output);
const centrifuge = convert({ type: 'mekanism:centrifuging', input: { ingredient: {
  type: 'neoforge:or', values: [chemical, intersection]
} } });
assert.deepEqual(centrifuge.input.ingredient, {
  type: 'mekanism:compound', children: [chemical, { type: 'mekanism:intersection', children: intersection.children }]
});
const water = { type: 'neoforge:or', values: ['minecraft:water', 'minecraft:flowing_water'] };
const fluid = convert({ type: 'mekanism:evaporating', input: { amount: 1, ingredient: water } });
assert.deepEqual(fluid.input.ingredient, water.values);
assert.throws(() => convert({ type: 'mekanism:separating', input: { ingredient: compound } }), /HolderSet/);
const load = convert({ 'neoforge:conditions': [{
  type: 'neoforge:or', values: [
    { type: 'neoforge:mod_loaded', modid: 'biomeswevegone' },
    { type: 'neoforge:not', value: { type: 'neoforge:tag_empty', tag: 'c:mushrooms' } }
  ]
}] });
assert.deepEqual(load['fabric:load_conditions'], [{
  condition: 'fabric:or', values: [
    { condition: 'fabric:all_mods_loaded', values: ['biomeswevegone'] },
    { condition: 'fabric:not', value: { condition: 'fabric:not', value: {
      condition: 'fabric:tags_populated', registry: 'minecraft:item', values: ['c:mushrooms']
    } } }
  ]
}]);
assert.throws(() => convert({ 'neoforge:conditions': [{ type: 'neoforge:unknown' }] }), /neoforge:unknown/);
console.log(stats);

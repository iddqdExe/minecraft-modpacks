// Из корня хаба — node --test packs/the-long-road/tests/era7-gems.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const data = fileURLToPath(new URL('../pack/datapacks/sbs-core/data/', import.meta.url));
const mods = fileURLToPath(new URL('../../../mods/', import.meta.url));
const mek = join(mods, 'mekanism/original/src/datagen/generated/mekanism/data');
const ori = join(mods, 'oritech/src/generated/resources/data');
const read = file => JSON.parse(readFileSync(file, 'utf8'));
const disabled = { 'fabric:load_conditions': [{ condition: 'fabric:false' }] };
const withMek = [{ condition: 'fabric:all_mods_loaded', values: ['mekanism'] }];
const disabledMek = { 'fabric:load_conditions': [...withMek, ...disabled['fabric:load_conditions']] };

// Ключом служит путь ресурса. Проверяем рецепт, который перекроет оригинал в сборке.
function recipe(ns, id) {
  const file = `${ns}/recipe/${id}.json`;
  if (existsSync(join(data, file))) return read(join(data, file));
  return read(join({ mekanism: mek, oritech: ori }[ns], file));
}
const diamond = id => recipe('mekanism', 'processing/diamond/' + id);
const netherite = id => recipe('mekanism', 'processing/netherite/' + id);
const dust = 'sbs_core:diamond_dust';
const fullDust = 'mekanism:dust_diamond';
const gem = 'minecraft:diamond';
const debris = 'minecraft:ancient_debris';
const scrap = 'minecraft:netherite_scrap';

test('кузня за две руды даёт 12 пыли на три алмаза, включая вариант с аддоном выхода', () => {
  const forge = recipe('oritech', 'fragment_forge/diamondore');
  assert.equal(forge.type, 'oritech:fragment_forge');
  assert.deepEqual(forge.itemInputs, ['#minecraft:diamond_ores']);
  // FragmentForgeBlockEntity удваивает все стопки после первой, в том числе с комбинированным аддоном.
  assert.deepEqual(forge.itemResults, [{ count: 6, id: dust }]);
  const press = recipe('sbs_core', 'diamond_from_dust');
  assert.equal(press.heat_requirement, 'superheated');
  assert.deepEqual(press.ingredients, Array(4).fill(dust));
  assert.deepEqual(press.results, [{ id: gem }]);
  assert.equal(2 * forge.itemResults[0].count / press.ingredients.length, 3);
});

test('обогатитель даёт два алмаза с руды, дробление готового алмаза обратимо только 1 к 1', () => {
  const ore = diamond('from_ore');
  assert.equal(ore.type, 'mekanism:enriching');
  assert.deepEqual(ore.input, { count: 1, ingredient: '#c:ores/diamond' });
  assert.deepEqual(ore.output, { count: 2, id: gem });
  const crusher = diamond('to_dust');
  assert.equal(crusher.type, 'mekanism:crushing');
  assert.deepEqual(crusher.input, { count: 1, ingredient: '#c:gems/diamond' });
  assert.deepEqual(crusher.output, { id: fullDust });
  const back = diamond('from_dust');
  assert.equal(back.type, 'mekanism:enriching');
  assert.deepEqual(back.input, { count: 1, ingredient: fullDust });
  assert.deepEqual(back.output, { id: gem });
});

test('обогатитель не принимает 1–3 пыли SBS, четыре с руды или снаряжения дают один алмаз', () => {
  const path = 'sbs_core/recipe/enriching/diamond_from_sbs_dust.json';
  const routes = [diamond('from_dust')];
  if (existsSync(join(data, path))) routes.push(read(join(data, path)));
  const matching = routes.filter(({ input }) => [dust, '#c:dusts/diamond'].includes(input.ingredient));
  assert.equal(matching.length, 1);
  const [route] = matching;
  assert.equal(route.type, 'mekanism:enriching');
  assert.deepEqual(route.output, { id: gem });
  const yieldFor = n => Math.floor(n / (route.input.count ?? 1));
  assert.deepEqual([1, 2, 3, 4, 6, 12].map(yieldFor), [0, 0, 0, 1, 1, 3]);
  assert.deepEqual(route.input, { count: 4, ingredient: dust });
  assert.deepEqual(route['fabric:load_conditions'], withMek);
  for (const id of ['diamondore', 'recycle/diamond']) {
    const r = recipe('oritech', 'pulverizer/' + id);
    assert.deepEqual(r.itemResults, [{ count: 4, id: dust }]);
    assert.equal(yieldFor(r.itemResults[0].count), 1);
  }
});

for (const [prefix, stone] of [['', 'normal'], ['deepslate_', 'deepslate']]) {
  const ore = prefix + 'diamond_ore';
  test(`Combiner за ${ore} требует пять полных пылей, дробление и повторная добыча не умножают их`, () => {
    const combiner = diamond('to_' + prefix + 'ore');
    assert.equal(combiner.type, 'mekanism:combining');
    assert.deepEqual(combiner.main_input, { count: 5, ingredient: fullDust });
    assert.deepEqual(combiner.extra_input, { count: 1, ingredient: '#c:cobblestones/' + stone });
    assert.deepEqual(combiner.output, { id: 'minecraft:' + ore });
    const loot = read(join(data, 'minecraft/loot_table/blocks', ore + '.json'));
    assert.equal(loot.pools.length, 1);
    assert.deepEqual(loot.pools[0].entries, [{ type: 'minecraft:item', name: combiner.output.id }]);
    assert.equal(loot.pools[0].rolls, 1);
    const wheels = recipe('create', 'crushing/' + ore);
    assert.equal(wheels.ingredient, combiner.output.id);
    assert.deepEqual(wheels.results.filter(r => [dust, fullDust, gem].includes(r.id)), [
      { count: 2, id: dust }, { chance: prefix ? 0.75 : 0.5, id: dust },
    ]);
    for (const furnace of ['smelting', 'blasting']) {
      assert.deepEqual(recipe('minecraft', 'diamond_from_' + furnace + '_' + ore), disabled);
    }
  });
}

test('общая пыль не заменяет полную в химии, экипировке и якоре, без Mekanism замены не грузятся', () => {
  for (const id of [
    'chemical_conversion/diamond/from_dust', 'oxidizing/diamond/from_dust',
    'free_runners_armored', 'jetpack_armored', 'upgrade/anchor',
    'processing/diamond/from_dust', 'processing/diamond/to_ore', 'processing/diamond/to_deepslate_ore',
  ]) {
    const original = readFileSync(join(mek, 'mekanism/recipe', id + '.json'), 'utf8');
    const expected = JSON.parse(original, (_, value) => value === '#c:dusts/diamond' ? fullDust : value);
    assert.deepEqual(recipe('mekanism', id), { ...expected, 'fabric:load_conditions': withMek }, id);
  }
});

test('другие рецепты портов и датапака не принимают общую пыль и не создают дешёвый незерит', () => {
  const files = new Map();
  for (const root of [mek, ori, data]) {
    for (const ns of readdirSync(root)) {
      const dir = join(root, ns, 'recipe');
      if (!existsSync(dir)) continue;
      for (const file of readdirSync(dir, { recursive: true })) {
        if (file.endsWith('.json')) files.set(ns + ':' + file.replaceAll('\\', '/').slice(0, -5), join(dir, file));
      }
    }
  }
  const dustInputs = [], ingots = [];
  for (const [id, file] of files) {
    const { output, result, results = [], itemResults = [], ...inputs } = read(file);
    if (/"(?:#c:dusts(?:\/diamond)?|sbs_core:diamond_dust)"/.test(JSON.stringify(inputs))) dustInputs.push(id);
    if ([output, result, ...results, ...itemResults].some(r =>
      ['mekanism:dust_netherite', 'minecraft:netherite_ingot'].includes(r?.id))) ingots.push(id);
  }
  assert.deepEqual(dustInputs.sort(), ['sbs_core:diamond_from_dust', 'sbs_core:enriching/diamond_from_sbs_dust']);
  assert.deepEqual(ingots.sort(), [
    'mekanism:processing/netherite/ingot_from_dust_blasting',
    'mekanism:processing/netherite/ingot_from_dust_smelting',
    'mekanism:processing/netherite/ingot_to_dust',
  ]);
});

test('с обломка выходят два лома напрямую или три через дробление и очистку', () => {
  for (const [ns, id] of [['oritech', 'fragment_forge/netheritescrap'], ['sbs_core', 'pulverizer/ancient_debris']]) {
    const r = recipe(ns, id);
    assert.deepEqual(r.itemInputs, [debris]);
    assert.deepEqual(r.itemResults, [{ count: 2, id: scrap }]);
  }
  const direct = netherite('ancient_debris_to_scrap');
  const crusher = netherite('ancient_debris_to_dirty_scrap');
  const clean = netherite('dirty_scrap_to_scrap');
  assert.equal(direct.type, 'mekanism:enriching');
  assert.deepEqual(direct.input, { count: 1, ingredient: '#c:ores/netherite_scrap' });
  assert.deepEqual(direct.output, { count: 2, id: scrap });
  assert.equal(crusher.type, 'mekanism:crushing');
  assert.deepEqual(crusher.input, direct.input);
  assert.deepEqual(crusher.output, { count: 3, id: 'mekanism:dirty_netherite_scrap' });
  assert.equal(clean.type, 'mekanism:enriching');
  assert.deepEqual(clean.input, { count: 1, ingredient: crusher.output.id });
  assert.deepEqual(clean.output, { id: scrap });
});

test('дробление слитка и плавка взаимны, Combiner расходует два слитка ради максимум трёх ломов', () => {
  const crusher = netherite('ingot_to_dust');
  assert.deepEqual(crusher.input, { count: 1, ingredient: '#c:ingots/netherite' });
  assert.deepEqual(crusher.output, { id: 'mekanism:dust_netherite' });
  for (const furnace of ['smelting', 'blasting']) {
    const back = netherite('ingot_from_dust_' + furnace);
    assert.equal(back.ingredient, crusher.output.id);
    assert.deepEqual(back.result, { id: 'minecraft:netherite_ingot' });
  }
  const combine = netherite('dust_to_ancient_debris');
  assert.deepEqual(combine.main_input, { count: 2, ingredient: '#c:dusts/netherite' });
  assert.deepEqual(combine.output, { id: debris });
  assert.deepEqual(read(join(mek, 'c/tags/item/dusts/netherite.json')).values, [crusher.output.id]);
  assert.ok(netherite('ancient_debris_to_dirty_scrap').output.count < combine.main_input.count * 4);
});

test('цена слитка — ванильные 4 лома и 4 золота, без литейной печи и золотой инфузии', () => {
  assert.ok(!existsSync(join(data, 'minecraft/recipe/netherite_ingot.json')));
  assert.deepEqual(recipe('oritech', 'foundry/alloy/netherite'), disabled);
  assert.deepEqual(netherite('scrap_to_dust'), disabledMek);
});

test('с рецептом золотой инфузии убрано достижение с обеими ссылками на него', () => {
  const path = 'mekanism/advancement/recipes/processing/netherite/scrap_to_dust.json';
  const adv = read(join(existsSync(join(data, path)) ? data : mek, path));
  assert.deepEqual(adv, disabledMek);
});

const pack = fileURLToPath(new URL('../pack/datapacks/sbs-core/', import.meta.url));
const overlays = read(join(pack, 'pack.mcmeta'))['fabric:overlays'].entries.map(e => join(pack, e.directory, 'data'));
const ids = values => values.map(v => (typeof v === 'string' ? v : v.id));

// Значения тега из модов SBS Core и Mekanism, затем датапака: файл с replace заменяет всё, что было раньше.
function commonTag(path) {
  const file = `c/tags/item/${path}.json`;
  let values = [join(mods, 'sbs-core/src/main/resources/data'), mek]
    .filter(root => existsSync(join(root, file)))
    .flatMap(root => ids(read(join(root, file)).values));
  for (const root of [data, ...overlays]) {
    if (!existsSync(join(root, file))) continue;
    const tag = read(join(root, file));
    values = tag.replace ? ids(tag.values) : [...values, ...ids(tag.values)];
  }
  return values;
}

test('обменник Mekanism не меняет пыль SBS на полную: в общем теге алмазной пыли только полная', () => {
  // Oredictionificator принимает любой тег c:dusts/ и меняет предмет тега на другой предмет того же тега 1 к 1.
  assert.deepEqual(commonTag('dusts/diamond'), [fullDust]);
  // c:dusts без косой черты обменнику не подходит, пыль SBS остаётся просто пылью.
  assert.ok(commonTag('dusts').includes(dust));
});

test('ускоритель частиц не делает алмаз из угольной пыли и незеритовый лом из адаманта', () => {
  for (const id of ['particle/diamond', 'particle/netherite']) assert.deepEqual(recipe('oritech', id), disabled, id);
});

test('экстрактор на алмазном узле даёт две пыли SBS, то есть пол-алмаза за цикл', () => {
  const original = read(join(ori, 'oritech/recipe/deepdrill/diamond.json'));
  assert.deepEqual(recipe('oritech', 'deepdrill/diamond'), { ...original, itemResults: [{ count: 2, id: dust }] });
});

test('алмаз, незеритовый лом и алмазную пыль дают только рецепты из списка', () => {
  const roots = [
    mek, join(mods, 'mekanism/generators/original/src/datagen/generated/mekanismgenerators/data'),
    ori, join(mods, 'oritech/src/compat/generated/resources/data'), join(mods, 'powah/src/generated/resources/data'),
    data, ...overlays,
  ];
  const recipes = new Map();
  for (const root of roots) {
    if (!existsSync(root)) continue;
    for (const ns of readdirSync(root)) {
      const dir = join(root, ns, 'recipe');
      if (!existsSync(dir)) continue;
      for (const file of readdirSync(dir, { recursive: true })) {
        if (file.endsWith('.json')) recipes.set(ns + ':' + file.replaceAll('\\', '/').slice(0, -5), read(join(dir, file)));
      }
    }
  }
  const targets = [gem, scrap, dust, fullDust];
  const produced = {};
  for (const [id, json] of recipes) {
    if ((json['fabric:load_conditions'] ?? []).some(c => c.condition === 'fabric:false')) continue;
    const out = [];
    const walk = (node, inOutput) => {
      if (Array.isArray(node)) return node.forEach(n => walk(n, inOutput));
      if (!node || typeof node !== 'object') return;
      if (inOutput && targets.includes(node.id)) out.push(`${node.count ?? 1}${node.chance ? '@' + node.chance : ''} ${node.id}`);
      for (const [key, value] of Object.entries(node)) walk(value, inOutput || /result|output/i.test(key));
    };
    walk(json, false);
    if (out.length) produced[id] = out.join(' + ');
  }
  // Рецепты Create и ванили лежат в jar и здесь видны только переопределения датапака.
  // Нуклеосинтезатор берёт 4 мБ антиматерии, это 4 ведра полония: дорогой путь эндгейма, не обход.
  // Пила возвращает алмаз проигрывателя, переработка снаряжения — один алмаз за вещь из 2–8 алмазов.
  assert.deepEqual(produced, {
    'create:crushing/deepslate_diamond_ore': `2 ${dust} + 1@0.75 ${dust}`,
    'create:crushing/diamond_ore': `2 ${dust} + 1@0.5 ${dust}`,
    'mekanism:nucleosynthesizing/diamond': `1 ${gem}`,
    'mekanism:processing/diamond/from_dust': `1 ${gem}`,
    'mekanism:processing/diamond/from_ore': `2 ${gem}`,
    'mekanism:processing/diamond/to_dust': `1 ${fullDust}`,
    'mekanism:processing/netherite/ancient_debris_to_scrap': `2 ${scrap}`,
    'mekanism:processing/netherite/dirty_scrap_to_scrap': `1 ${scrap}`,
    'mekanism:sawing/jukebox': `1 ${gem}`,
    'oritech:deepdrill/diamond': `2 ${dust}`,
    'oritech:fragment_forge/diamondore': `6 ${dust}`,
    'oritech:fragment_forge/netheritescrap': `2 ${scrap}`,
    'oritech:fragment_forge/recycle/diamond': `1 ${gem}`,
    'oritech:fragment_forge/recycle/netherite_scrap': `1 ${scrap}`,
    'oritech:pulverizer/diamondore': `4 ${dust}`,
    'oritech:pulverizer/recycle/diamond': `4 ${dust}`,
    'oritech:pulverizer/recycle/netherite_scrap': `1 ${scrap}`,
    'sbs_core:diamond_from_dust': `1 ${gem}`,
    'sbs_core:enriching/diamond_from_sbs_dust': `1 ${gem}`,
    'sbs_core:pulverizer/ancient_debris': `2 ${scrap}`,
  });
});

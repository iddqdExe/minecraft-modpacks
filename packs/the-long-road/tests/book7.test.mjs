// Из корня хаба — node --test packs/the-long-road/tests/book7.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { before, chapters, items, marks, text } from './book-data.mjs';

const data = new URL('../pack/datapacks/sbs-core/data/sbs_core/', import.meta.url);
const read = file => readFileSync(new URL(file, data), 'utf8');
const json = file => JSON.parse(read(file + '.json'));
const commands = id => read('function/' + id + '.mcfunction').split('\n').filter(l => l && !l.startsWith('#'));
const id = key => 'sbs_core:era_7/' + key;
const quest = key => chapters[7].quests.find(q => q.id === 'e7/' + key);

test('две мировые отметки и ядро обязательны, эхо и полный комплект можно пропустить', () => {
  for (const key of ['five', 'reactor', 'core']) assert.ok(before('e7/gate').has('e7/' + key));
  for (const key of ['echo', 'full', 'wind', 'teleport', 'qio', 'suit']) {
    assert.equal(quest(key).optional, true);
    assert.ok(!before('e7/gate').has('e7/' + key));
    assert.equal(quest(key).rewards.find(r => r.type === 'xp').xp, 40);
  }
  assert.match(text('e7/echo'), /сильнейшая.*фрагмент Хранителя.*опасна.*пропустить/);
  assert.deepEqual(marks('e7/gate'), [id('five'), id('reactor')]);
  assert.deepEqual(commands('era/open_8'), ['function sbs_core:era/set {n:8,name:"Дракон",sub:"Путь в Aether открыт"}']);
});

test('рецепт стартового реактора и подготовка блока руды', () => {
  const reactor = text('e7/reactor');
  assert.match(reactor, /Powah.*Oritech.*деления Mekanism/);
  assert.match(reactor, /Реактор \(Начальный\).*три небольших основных конденсатора.*элитная схема.*36 блоков.*9 корпусов.*27 конденсаторов.*9 схем.*36 порций/);
  assert.match(text('e7/infuser'), /осмий.*пять слитков.*Шёлковым касанием/i);
  assert.match(text('e7/five'), /блока железной руды.*сырое железо.*не подходит.*инъекц.*очист.*дробител.*обогащ.*плавильн/i);
  assert.match(text('e7/triple'), /сырого железа.*2 глыбы/);
  assert.match(text('e7/quad'), /3 .*сырого железа.*8 осколков/);
  assert.match(text('e7/crystals'), /3 .*сырого железа.*10 кристаллов/);
  assert.match(text('e7/core'), /четыре жемчужины.*атомн.*золот.*алмаз/i);
});

test('только чтение мировых флагов, пропуск получивших и один таймер на мир', () => {
  const sync = 'era_7/sync';
  const loop = 'schedule function sbs_core:' + sync + ' 5s replace';
  assert.deepEqual(commands('load').filter(l => l.includes(sync)), [loop]);
  assert.ok(!commands('tick').some(l => l.includes(sync)));
  const expected = [loop];
  for (const key of ['five', 'reactor']) {
    assert.deepEqual(json('advancement/era_7/' + key), {
      criteria: { done: { trigger: 'minecraft:impossible' } },
    });
    assert.deepEqual(json('predicate/era_7/' + key), {
      type: 'minecraft:int_value_check',
      value: { type: 'minecraft:score', target: { type: 'minecraft:fixed', name: '#' + key }, score: 'tlr_tech' },
      test: 1,
    });
    const adv = id(key);
    expected.push('execute if predicate ' + adv + ' as @a[advancements={' + adv + '=false}] run advancement grant @s only ' + adv);
  }
  assert.deepEqual(commands(sync), expected);
});

// Сверяем партии из подсказок с исходниками порта. Замена в сборке имеет приоритет.
const upstream = new URL('../../../mods/mekanism/original/src/datagen/generated/mekanism/data/mekanism/recipe/', import.meta.url);
function recipe(name) {
  const override = new URL('../mekanism/recipe/' + name + '.json', data);
  return JSON.parse(readFileSync(existsSync(override) ? override : new URL(name + '.json', upstream), 'utf8'));
}

test('квестовые стопки получаются из одного блока железной руды', () => {
  const iron = path => recipe('processing/iron/' + path);
  for (const [step, key, raw, count] of [['clump', 'triple', 1, 2], ['shard', 'quad', 3, 8]]) {
    const ore = iron(step + '/from_ore');
    assert.deepEqual(ore.item_input, { count: 1, ingredient: '#c:ores/iron' });
    assert.ok(quest(key).tasks.some(t => t.item === ore.output.id && t.count === ore.output.count));
    const batch = iron(step + '/from_raw_ore');
    assert.equal(batch.item_input.count, raw);
    assert.equal(batch.output.count, count);
  }
  const ore = iron('slurry/dirty/from_ore');
  const raw = iron('slurry/dirty/from_raw_ore');
  const wash = iron('slurry/clean');
  const crystal = iron('crystal/from_slurry');
  const washes = ore.output.amount / wash.chemical_input.amount;
  assert.equal(ore.item_input.count, 1);
  assert.equal(washes * wash.fluid_input.amount, 5000);
  const crystals = washes * wash.output.amount / crystal.input.amount;
  assert.ok(quest('crystals').tasks.some(t => t.item === crystal.output.id && t.count === crystals));
  assert.equal(raw.item_input.count, 3);
  assert.equal(raw.output.amount / ore.output.amount * crystals, 10);
  for (const step of ['shard/from_crystal', 'clump/from_shard', 'dirty_dust/from_clump', 'dust/from_dirty_dust']) {
    const r = iron(step);
    assert.equal((r.item_input ?? r.input).count, 1, step);
    assert.equal(r.output.count ?? 1, 1, step);
  }
  const ingot = iron('ingot/from_dust_smelting').result;
  assert.equal(ingot.id, 'minecraft:iron_ingot');
  assert.equal(crystals * (ingot.count ?? 1), 5);
  assert.deepEqual(marks('e7/five'), [id('five')]);
});

test('в ядре телепортации четыре жемчужины, два атомных сплава, два слитка золота и алмаз', () => {
  const core = recipe('teleportation_core');
  assert.deepEqual(core.pattern.map(row => [...row].map(c => core.key[c])), [
    ['#c:ender_pearls', '#mekanism:alloys/atomic', '#c:ender_pearls'],
    ['#c:ingots/gold', '#c:gems/diamond', '#c:ingots/gold'],
    ['#c:ender_pearls', '#mekanism:alloys/atomic', '#c:ender_pearls'],
  ]);
  assert.equal(core.result.id, items('e7/core')[0]);
});

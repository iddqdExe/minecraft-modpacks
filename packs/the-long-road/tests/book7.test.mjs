// Из корня хаба — node --test packs/the-long-road/tests/book7.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync, readdirSync } from 'node:fs';

const data = new URL('../pack/datapacks/sbs-core/data/sbs_core/', import.meta.url);
const read = file => readFileSync(new URL(file, data), 'utf8');
const json = file => JSON.parse(read(file + '.json'));
const commands = id => read('function/' + id + '.mcfunction').split('\n').filter(l => l && !l.startsWith('#'));
const dir = 'justquests/quests/era_7/';
const quest = name => json(dir + name);
const keys = () => readdirSync(new URL(dir, data)).map(f => f.replace(/\.json$/, ''));
const prev = 'sbs_core:era_6/gate';
const id = key => 'sbs_core:era_7/' + key;
const have = (item, count = 1) => ({ type: 'justquests:have_item', item, count });
const mek = (item, count) => have('mekanism:' + item, count);
const gain = key => ({ type: 'justquests:gain_advancement', advancement: id(key) });
const goals = {
  osmium: [mek('ingot_osmium', 5)],
  infuser: [mek('metallurgic_infuser')],
  circuits: [mek('alloy_infused', 4), mek('basic_control_circuit', 4)],
  casings: [mek('steel_casing', 3)],
  separator: [mek('electrolytic_separator')],
  triple: [mek('clump_iron', 3)],
  elite: [mek('elite_control_circuit', 2)],
  brine: [mek('thermal_evaporation_controller'), mek('thermal_evaporation_valve', 3)],
  quad: [mek('shard_iron', 4)],
  atomic: [mek('alloy_atomic', 2)],
  acid: [mek('chemical_oxidizer'), mek('rotary_condensentrator')],
  crystallizer: [mek('chemical_dissolution_chamber'), mek('chemical_washer'), mek('chemical_crystallizer')],
  crystals: [mek('crystal_iron', 5)],
  five: [gain('five'), have('minecraft:iron_ingot', 5)],
  reactor: [gain('reactor')],
  core: [mek('teleportation_core')],
  gate: [gain('five'), gain('reactor')],
};

test('глава требует только ядро Mekanism, все задания достижимы от врат 6 без циклов', () => {
  assert.deepEqual(keys().sort(), Object.keys(goals).sort());
  const done = new Set([prev]);
  for (const [i, key] of Object.keys(goals).entries()) {
    const q = quest(key);
    assert.deepEqual(q['fabric:load_conditions'], [{ condition: 'fabric:all_mods_loaded', values: ['mekanism'] }], key);
    assert.equal(q.sort, (i + 1) * 10, key);
    assert.ok(q.requires.length && q.requires.every(dep => done.has(dep)), key);
    done.add(id(key));
    assert.equal(q.team ?? false, key === 'gate', key);
    assert.equal(q.repeatable ?? false, false, key);
    assert.doesNotMatch(JSON.stringify(q), /mekanismgenerators:/, key);
    assert.match(q.title, /[а-яё]/i);
    assert.doesNotMatch(q.description, /tlr_tech|sbs_core|advancement|scoreboard/i);
  }
});

test('предметные цели и отдельные подписи скрытых достижений', () => {
  for (const [key, expected] of Object.entries(goals)) {
    const { objectives } = quest(key);
    assert.deepEqual(objectives.map(({ label, ...o }) => o), expected, key);
    for (const o of objectives) {
      if (o.advancement) assert.match(o.label, o.advancement === id('five') ? /×5/ : /реактор/i);
    }
  }
});

test('участники могут разделить работу и принять врата после обоих запусков', () => {
  for (const key of ['five', 'reactor', 'gate']) assert.deepEqual(quest(key).requires, [prev]);
  const gate = quest('gate');
  assert.equal(gate.objectives.length, 2);
  assert.ok(gate.objectives.every(o => !o.group));
  assert.deepEqual(gate.rewards.filter(r => r.type === 'justquests:command'), [
    { type: 'justquests:command', command: 'function sbs_core:era/open_8' },
  ]);
  assert.deepEqual(commands('era/open_8'), ['function sbs_core:era/set {n:8,name:"Дракон",sub:"Путь в Aether открыт"}']);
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

test('награды дают 845 очков, еду и трубы без металлов и готовых машин', () => {
  let total = 0;
  for (const key of keys()) {
    const { rewards } = quest(key);
    const xp = rewards.filter(r => r.type === 'justquests:xp');
    assert.equal(xp.length, 1, key);
    assert.ok(Number.isInteger(xp[0].amount) && xp[0].amount > 0, key);
    total += xp[0].amount;
    for (const r of rewards) {
      if (r.type === 'justquests:xp') continue;
      if (r.type === 'justquests:command') assert.equal(key, 'gate');
      else {
        assert.equal(r.type, 'justquests:give_item');
        if (r.item !== 'minecraft:cooked_beef') {
          assert.equal(key, 'gate');
          assert.equal(r.item, 'mekanism:basic_pressurized_tube');
        }
      }
    }
  }
  assert.equal(total, 845);
  assert.deepEqual(quest('gate').rewards.filter(r => r.type === 'justquests:give_item'), [
    { type: 'justquests:give_item', item: 'minecraft:cooked_beef', count: 12 },
    { type: 'justquests:give_item', item: 'mekanism:basic_pressurized_tube', count: 16 },
  ]);
});

test('руда и сырьё дают разный выход, ядро собирается до похода в Aether', () => {
  assert.match(quest('triple').description, /сырого железа.*2 глыбы/);
  assert.match(quest('quad').description, /3 .*сырого железа.*8 осколков/);
  assert.match(quest('crystals').description, /3 .*сырого железа.*10 кристаллов/);
  assert.match(quest('five').description, /инъекц.*очист.*дробител.*обогащ.*плавильн/i);
  assert.match(quest('reactor').description, /Powah.*Oritech.*деления Mekanism/);
  assert.match(quest('core').description, /четыре жемчужины.*атомн.*золот.*алмаз/i);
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
    assert.deepEqual(quest(key).objectives, [have(ore.output.id, ore.output.count)]);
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
  assert.deepEqual(quest('crystals').objectives, [have(crystal.output.id, crystals)]);
  assert.equal(raw.item_input.count, 3);
  assert.equal(raw.output.amount / ore.output.amount * crystals, 10);
  for (const step of ['shard/from_crystal', 'clump/from_shard', 'dirty_dust/from_clump', 'dust/from_dirty_dust']) {
    const r = iron(step);
    assert.equal((r.item_input ?? r.input).count, 1, step);
    assert.equal(r.output.count ?? 1, 1, step);
  }
  const ingot = iron('ingot/from_dust_smelting').result;
  assert.deepEqual(quest('five').objectives[1], have(ingot.id, crystals * (ingot.count ?? 1)));
});

test('в ядре телепортации четыре жемчужины, два атомных сплава, два слитка золота и алмаз', () => {
  const core = recipe('teleportation_core');
  assert.deepEqual(core.pattern.map(row => [...row].map(c => core.key[c])), [
    ['#c:ender_pearls', '#mekanism:alloys/atomic', '#c:ender_pearls'],
    ['#c:ingots/gold', '#c:gems/diamond', '#c:ingots/gold'],
    ['#c:ender_pearls', '#mekanism:alloys/atomic', '#c:ender_pearls'],
  ]);
  assert.equal(core.result.id, quest('core').objectives[0].item);
});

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

// Сырой уран остаётся на рецепте порта. Учитываем и второй проход, если машина вернёт сырьё.
const uranium = (name) => {
  const file = `oritech/recipe/pulverizer/${name}.json`;
  const upstream = path.join(here, '../../../mods/oritech/src/generated/resources/data', file);
  return readJson(fs.existsSync(path.join(data, file)) ? path.join(data, file) : upstream);
};

for (const [name, input] of [['uraniumore', 'deepslate_uranium_ore'], ['uraniumcrystal', 'uranite_crystal']]) {
  test(`уран Oritech: ${input} и обычная добыча дают по 2 пыли за всю цепочку`, () => {
    const raw = uranium('uranium');
    const dust = { count: 2, id: 'oritech:uranium_dust' };
    assert.deepEqual(raw, {
      type: 'oritech:pulverizer', time: 50, itemInputs: ['#c:raw_materials/uranium'], itemResults: [dust],
    });
    const block = uranium(name);
    const total = block.itemResults.reduce((sum, { id, count = 1 }) =>
      sum + count * (id === 'oritech:raw_uranium' ? raw.itemResults[0].count : 1), 0);
    assert.equal(total, 2);
    assert.deepEqual(block, { ...raw, itemInputs: [`oritech:${input}`] });
  });
}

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

// Доменная печь даёт один слиток с каждой дроблёной единицы. Кирка без чар даёт 2–5 меди.
for (const metal of ['iron', 'gold', 'zinc', 'copper']) {
  test(`колёса Create: глубинная руда ${metal} — максимум ×2 к средней добыче, опыт и порода остаются`, () => {
    const block = `deepslate_${metal}_ore`;
    const ns = metal === 'zinc' ? 'create' : 'minecraft';
    const xp = { chance: 0.75, id: 'create:experience_nugget' };
    if (metal === 'gold') xp.count = 2;
    assert.deepEqual(recipe('create', `crushing/${block}`), {
      type: 'create:crushing', ingredient: `${ns}:${block}`, processing_time: 350,
      results: [
        { count: metal === 'copper' ? 7 : 2, id: `create:crushed_raw_${metal}` },
        xp, { chance: 0.125, id: 'minecraft:cobbled_deepslate' },
      ],
    });
  });
}

test('колёса Create: золотая руда Незера даёт 6 самородков, опыт и незерак', () => {
  assert.deepEqual(recipe('create', 'crushing/nether_gold_ore'), {
    type: 'create:crushing', ingredient: 'minecraft:nether_gold_ore', processing_time: 350,
    results: [
      { count: 6, id: 'minecraft:gold_nugget' },
      { chance: 0.75, id: 'create:experience_nugget' },
      { chance: 0.125, id: 'minecraft:netherrack' },
    ],
  });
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

test('алмазное снаряжение в Oritech возвращает один алмаз только после спекания', () => {
  const recycle = recipe('oritech', 'pulverizer/recycle/diamond');
  assert.deepEqual(recycle, {
    type: 'oritech:pulverizer', time: 50, itemInputs: ['#oritech:recyclable/diamond'],
    itemResults: [{ count: 4, id: 'sbs_core:diamond_dust' }],
  });
  const [{ id, count }] = recycle.itemResults;
  assert.deepEqual(recipe('sbs_core', 'diamond_from_dust'), {
    type: 'create:compacting', heat_requirement: 'superheated',
    ingredients: Array(count).fill(id), results: [{ id: 'minecraft:diamond' }],
  });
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

const noSteel = (r, name) => assert.doesNotMatch(JSON.stringify(r), /#c:ingots\/steel/, name);

test('ядро машин 2 — вокруг латунного корпуса Create', () => {
  for (const [name, frame] of [['crafting/core2', '#c:ingots/copper'], ['crafting/core2alt', '#c:ingots/iron']]) {
    const r = recipe('oritech', name);
    assert.deepEqual(r.pattern, ['sss', 'scs', 'sss'], name);
    assert.deepEqual(r.key, { c: 'create:brass_casing', s: frame }, name);
    assert.deepEqual(r.result, { id: 'oritech:machine_core_2' }, name);
  }
});

const furnaceKey = { b: '#c:player_workstations/furnaces', s: 'oritech:magnetic_coil', a: 'create:brass_casing' };

test('базовый генератор требует латунный корпус до появления стали', () => {
  assert.deepEqual(recipe('oritech', 'crafting/basicgen'), {
    type: 'minecraft:crafting_shaped', category: 'misc', pattern: ['as ', 'fbf', ' c '],
    key: { ...furnaceKey, c: '#c:ingots/copper', f: '#c:ingots/nickel' },
    result: { id: 'oritech:basic_generator' },
  });
});

for (const [name, material] of [['electricfurnace', '#c:silicon'], ['electricfurnacealt', '#c:ingots/platinum']]) {
  test(`электропечь с ${material} требует латунный корпус`, () => {
    assert.deepEqual(recipe('oritech', `crafting/${name}`), {
      type: 'minecraft:crafting_shaped', category: 'misc', pattern: ['as ', 'mbc', 'f f'],
      key: { ...furnaceKey, c: '#c:ingots/electrum', f: '#c:ingots/copper', m: material },
      result: { id: 'oritech:powered_furnace' },
    });
  });
}

test('мотор руками — точный механизм, чугун, никель и катушка, без стали', () => {
  const r = recipe('oritech', 'motor');
  assert.deepEqual(r.pattern, [' s ', 'wcw', 'wpw']);
  assert.deepEqual(r.key, { s: '#c:ingots/nickel', w: '#c:ingots/cast_iron', c: 'oritech:magnetic_coil', p: 'create:precision_mechanism' });
  assert.deepEqual(r.result, { id: 'oritech:motor' });
  noSteel(r, 'motor');
});

test('катушка руками — никель и чугун, без стали', () => {
  const r = recipe('oritech', 'magnetic_coil');
  assert.deepEqual(r.pattern, ['iii', 'ccc', 'iii']);
  assert.deepEqual(r.key, { c: '#c:ingots/cast_iron', i: '#c:ingots/nickel' });
  assert.deepEqual(r.result, { count: 4, id: 'oritech:magnetic_coil' });
  noSteel(r, 'magnetic_coil');
});

test('сборщик — 2 мотора из одного точного механизма', () => {
  const r = recipe('oritech', 'assembler/motor');
  assert.equal(r.type, 'oritech:assembler');
  assert.deepEqual(r.itemInputs, ['create:precision_mechanism', '#c:ingots/steel', '#c:ingots/nickel', 'oritech:magnetic_coil']);
  assert.deepEqual(r.itemResults, [{ count: 2, id: 'oritech:motor' }]);
  assert.equal(r.time, 24);
});

test('диэлектрический корпус Powah — латунный корпус и чугун вместо железа', () => {
  const r = recipe('powah', 'crafting/dielectric_casing');
  assert.deepEqual(r.pattern, ['ihi', 'vbv', 'ihi']);
  assert.deepEqual(r.key, { h: 'powah:dielectric_rod_horizontal', v: 'powah:dielectric_rod', i: '#c:ingots/cast_iron', b: 'create:brass_casing' });
  assert.doesNotMatch(JSON.stringify(r), /minecraft:iron_ingot/);
});

test('сталь не в верстаке: рецепт и его достижение убраны, литейная печь не тронута', () => {
  assert.deepEqual(recipe('oritech', 'steel_ingot'), REMOVER);
  assert.deepEqual(readJson(path.join(data, 'oritech', 'advancement', 'recipes', 'misc', 'steel_ingot.json')), REMOVER);
  assert.equal(fs.existsSync(path.join(data, 'oritech', 'recipe', 'foundry', 'alloy', 'steel.json')), false);
});

// Значения одной секции toml-конфига Forge (отступы — табы, комментарии «#»).
const tomlSection = (file, section) => {
  const out = {};
  let inside = false;
  for (const raw of fs.readFileSync(file, 'utf8').split('\n')) {
    const line = raw.trim();
    if (line.startsWith('[')) { inside = line === `[${section}]`; continue; }
    const kv = /^([A-Za-z0-9_]+)\s*=\s*(.+)$/.exec(line);
    if (inside && kv) out[kv[1]] = kv[2];
  }
  return out;
};

test('экстрактор Oritech — 200 шагов на руду (около 200 000 RF), энергия на шаг прежняя', () => {
  const s = tomlSection(path.join(pack, 'config', 'oritech-common.toml'), 'machineSettings.bedrockExtractorConfig');
  assert.equal(s.stepsPerOre, '200');
  assert.equal(s.energyPerStep, '1024');
});

test('флаг эпохи 7 «Индустрия» и обычный подзаголовок эпохи 6', () => {
  const fn = (n) => fs.readFileSync(path.join(data, 'sbs_core', 'function', 'era', `open_${n}.mcfunction`), 'utf8');
  assert.match(fn(7), /^function sbs_core:era\/set \{n:7,name:"Индустрия",sub:"Главы появятся вместе с портом Mekanism"\}$/m);
  assert.match(fn(6), /^function sbs_core:era\/set \{n:6,name:"Энергия",sub:"Новая глава в книге квестов \(J\)"\}$/m);
});

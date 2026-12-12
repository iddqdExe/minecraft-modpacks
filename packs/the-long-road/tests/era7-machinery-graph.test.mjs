// Один воспроизводимый маршрут до Энда. Проверяется доступность с повторным изготовлением
// расходуемых машин. Для линии ×5 дополнительно проверяем непрерывность и размеры партий.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import { join } from 'node:path';
import { allMods, read, recipe, resources } from './machinery/resources.mjs';
import { base, direct, generators, industry, line, reactors, upper } from './machinery/routes.mjs';

const words = text => text.trim().split(/\s+/);
const early = words(`
  create:precision_mechanism create:brass_casing #c:ingots/cast_iron
  oritech:raw_nickel oritech:raw_platinum oritech:still_oil oritech:raw_uranium powah:uraninite_raw
  #minecraft:coals #minecraft:planks #minecraft:sand #minecraft:water
  minecraft:water minecraft:lava minecraft:apple minecraft:iron_ingot minecraft:iron_bars minecraft:iron_nugget
  minecraft:furnace minecraft:blast_furnace minecraft:cauldron minecraft:crafter minecraft:crafting_table
  minecraft:clay_ball minecraft:lava_bucket minecraft:redstone minecraft:redstone_block minecraft:quartz
  minecraft:glass_bottle minecraft:wheat minecraft:stone minecraft:chest minecraft:dropper minecraft:brewing_stand
  minecraft:amethyst_block minecraft:ender_eye minecraft:sulfur minecraft:hopper minecraft:blaze_powder
  #c:ingots/copper #c:ingots/iron #c:ingots/gold #c:ingots/netherite #c:dusts/redstone #c:ores/iron
  #c:raw_materials/iron #c:raw_materials/gold #c:raw_materials/copper #c:storage_blocks/copper
  #c:storage_blocks/iron #c:storage_blocks/redstone #c:storage_blocks/quartz #c:gems/diamond #c:gems/emerald
  #c:gems/quartz #c:gems/amethyst #c:ender_pearls #c:buckets/empty #c:buckets/lava #c:glass_blocks
  #c:glass_blocks/cheap #c:glass_panes #c:chests #c:chests/wooden #c:obsidians/normal
  #c:player_workstations/furnaces #c:rods/blaze #c:nether_stars #c:leathers
`);
const minerals = words('mekanism:raw_osmium mekanism:raw_tin mekanism:fluorite_gem mekanism:raw_lead mekanism:raw_uranium');
const coreMods = ['oritech', 'powah', 'mekanism'];
const machines = {
  'minecraft:crafting_shaped': [],
  'minecraft:crafting_shapeless': [],
  'minecraft:smelting': ['minecraft:furnace'],
  'powah:energizing': ['FE', 'powah:energizing_orb', 'powah:energizing_rod_starter'],
  'oritech:pulverizer': ['FE', 'oritech:pulverizer'],
  'oritech:centrifuge_fluid': ['FE', 'oritech:centrifuge', 'oritech:machine_core_3', 'oritech:machine_fluid_addon', 'oritech:fluid_pipe'],
  'oritech:refinery': ['FE', 'oritech:refinery', 'oritech:machine_core_3', 'oritech:refinery_chamber_module', 'oritech:pump', 'oritech:fluid_pipe'],
  'oritech:atomic_forge': ['FE', 'oritech:atomic_forge', 'oritech:machine_core_3', 'oritech:enderic_laser', 'oritech:target_designator'],
  'oritech:reactor': ['oritech:nuclear_reactor_controller', 'oritech:reactor_wall', 'oritech:reactor_rod',
    'oritech:reactor_fuel_port', 'oritech:reactor_heat_vent', 'oritech:reactor_energy_port'],
  'mekanism:mek_data': [],
  'mekanism:chemical_conversion': [],
  'mekanism:evaporating': ['FE', 'mekanism:thermal_evaporation_controller', 'mekanism:thermal_evaporation_valve',
    'mekanism:thermal_evaporation_block', 'mekanism:resistive_heater', 'mekanism:basic_thermodynamic_conductor'],
};
for (const name of ['foundry', 'centrifuge', 'assembler']) {
  machines['oritech:' + name] = ['FE', 'oritech:' + name, 'oritech:machine_core_3'];
}
for (const [type, machine] of Object.entries({
  metallurgic_infusing: 'metallurgic_infuser', crushing: 'crusher', enriching: 'enrichment_chamber',
  purifying: 'purification_chamber', separating: 'electrolytic_separator', chemical_infusing: 'chemical_infuser',
  injecting: 'chemical_injection_chamber', compressing: 'osmium_compressor', oxidizing: 'chemical_oxidizer',
  rotary: 'rotary_condensentrator', dissolution: 'chemical_dissolution_chamber', washing: 'chemical_washer',
  crystallizing: 'chemical_crystallizer', centrifuging: 'isotopic_centrifuge',
})) machines['mekanism:' + type] = ['FE', 'mekanism:' + machine, 'mekanism:basic_universal_cable'];

function inputs(r) {
  if (r.pattern) return [...r.pattern.join('').replaceAll(' ', '')].map(key => r.key[key]);
  if (r.type === 'mekanism:rotary') return [r.fluid_input.ingredient]; // вода → пар
  return [...(r.ingredients ?? r.itemInputs ?? []), r.ingredient, r.input?.ingredient, r.item_input?.ingredient,
    r.chemical_input?.ingredient, r.fluid_input?.ingredient, r.left_input?.ingredient, r.right_input?.ingredient,
    r.fluidInput?.ingredient].filter(Boolean);
}

function outputs(r) {
  if (r.type === 'oritech:reactor') {
    assert.ok(r.time > 0);
    return ['start:oritech'];
  }
  return [r.result, r.output, r.output?.left, r.output?.right, r.chemical_output, ...(r.itemResults ?? []),
    ...(r.fluidOutputs ?? [])].map(stack => stack?.id).filter(Boolean);
}

// Теги выбранных рецептов не пересекаются по реестрам. Проверяем это при чтении.
function tagLookup(roots) {
  const cache = new Map();
  return function members(tag) {
    if (!cache.has(tag)) {
      const [ns, path] = tag.slice(1).split(':');
      const values = [];
      let registry;
      for (const kind of ['item', 'fluid', 'mekanism/chemical']) {
        for (const root of roots) {
          const file = join(root, 'data', ns, 'tags', kind, path + '.json');
          if (!existsSync(file)) continue;
          if (registry) assert.equal(registry, kind, tag);
          registry = kind;
          const data = read(file);
          if (data.replace) values.length = 0;
          for (const value of data.values) values.push(value.id ?? value);
        }
      }
      cache.set(tag, values);
    }
    return cache.get(tag);
  };
}

function graph(active, ids, starts = []) {
  const roots = resources(active);
  const members = tagLookup(roots);
  const edges = [];
  function edge(id, needs, gives) {
    assert.ok(needs.length && needs.every(value => typeof value === 'string') && gives.length, id);
    edges.push({ id, needs: [...new Set(needs)], gives });
  }
  edge('питание Powah', ['powah:furnator_starter', 'powah:energy_cable_starter', '#minecraft:coals'], ['FE']);
  edge('питание Oritech', ['oritech:basic_generator', 'oritech:energy_pipe', '#minecraft:coals'], ['FE']);
  for (const id of ids) {
    const r = recipe(id, roots);
    assert.ok(machines[r.type], id + ' — нет станка для ' + r.type);
    for (const cond of r['fabric:load_conditions'] ?? []) {
      assert.equal(cond.condition, 'fabric:all_mods_loaded', id);
      assert.ok(cond.values.every(mod => active.includes(mod)), id);
    }
    const needs = [...inputs(r), ...machines[r.type]];
    if (r.fluid_input || r.type === 'mekanism:evaporating' || r.type === 'mekanism:separating') {
      needs.push('mekanism:electric_pump', 'mekanism:basic_mechanical_pipe');
    }
    if (r.chemical_input || r.left_input || r.type === 'mekanism:separating' || r.type === 'mekanism:centrifuging') {
      needs.push('mekanism:basic_pressurized_tube');
    }
    edge(id, needs, outputs(r));
  }
  if (starts.includes('powah')) {
    const fuel = read(new URL('../../../mods/powah/src/generated/resources/data/powah/data_maps/item/reactor_fuel.json', import.meta.url));
    assert.ok(fuel.values['powah:uraninite'].fuelAmount > 0);
    edge('старт Powah', ['powah:reactor_starter', 'powah:uraninite', 'minecraft:water', '#c:buckets/empty'], ['start:powah']);
  }
  if (starts.includes('mekanism')) {
    edge('старт деления', ['mekanismgenerators:fission_reactor_casing', 'mekanismgenerators:fission_reactor_port',
      'mekanismgenerators:fission_fuel_assembly', 'mekanismgenerators:control_rod_assembly',
      'mekanism:fissile_fuel', 'mekanism:basic_pressurized_tube', 'mekanism:radioactive_waste_barrel',
      'mekanism:electric_pump', 'mekanism:basic_mechanical_pipe', 'minecraft:water'], ['start:mekanism']);
  }
  function solve(exclude = [], skip = []) {
    const seen = new Set(active.includes('mekanism') ? [...early, ...minerals] : early);
    for (const item of exclude) seen.delete(item);
    const has = (id, visited = []) => seen.has(id) || (id.startsWith('#') && !visited.includes(id)
      && members(id).some(value => has(value, [...visited, id])));
    const pending = new Set(edges.filter(edge => !skip.includes(edge.id)));
    const steps = [];
    while (pending.size) {
      const ready = [...pending].filter(e => e.needs.every(item => has(item)));
      if (!ready.length) break;
      for (const edge of ready) {
        pending.delete(edge);
        steps.push(edge.id);
        edge.gives.forEach(item => seen.add(item));
      }
    }
    const blocked = [...pending].map(e => [e.id, e.needs.filter(item => !has(item))]);
    return { seen, steps, blocked };
  }
  return { solve, members, edges, active };
}

function complete(model, goals = []) {
  const { steps, seen, blocked } = model.solve();
  assert.deepEqual(blocked, []);
  for (const goal of goals) assert.ok(seen.has(goal), goal);
  console.log(model.active.join(' + '), steps.length + ' достижимых шагов', ...goals);
  if (process.env.TLR_GRAPH === '1') {
    const edges = new Map(model.edges.map(edge => [edge.id, edge]));
    for (const id of steps) {
      const { needs, gives } = edges.get(id);
      console.log(id, needs.join(' '), '→', gives.join(' '));
    }
  }
}

const goals = ['mekanism:teleportation_core', 'mekanism:crystal_iron', 'mekanism:ultimate_control_circuit'];
const production = [...base, ...industry, ...line];

test('базовые машины и детали эпохи 6 собираются без Mekanism и без верхних машин', () => {
  for (const mods of [['oritech', 'powah'], coreMods, allMods]) {
    complete(graph(mods, base), ['oritech:steel_ingot', 'oritech:motor', 'oritech:machine_core_3',
      'powah:dielectric_casing', 'powah:energy_cell_blazing', 'oritech:jetpack']);
  }
});

function checkIron(model, route, expected) {
  let material = '#c:ores/iron';
  let count = 1;
  for (const id of route) {
    const r = recipe(id, resources(coreMods));
    const input = r.item_input ?? r.input ?? r.chemical_input ?? { ingredient: r.ingredient };
    const accepted = input.ingredient;
    assert.ok(accepted === material || (accepted.startsWith('#') && model.members(accepted).includes(material)), id);
    const output = r.output ?? r.result;
    const batch = input.amount ?? input.count ?? 1;
    assert.equal(count % batch, 0, id);
    count = count / batch * (output.amount ?? output.count ?? 1);
    material = output.id;
  }
  assert.equal(material, 'minecraft:iron_ingot');
  assert.equal(count, expected);
}

test('×3 не ждёт элитной схемы, ×4 не ждёт атомного сплава', () => {
  const model = graph(coreMods, [...base, ...industry, ...direct, ...line.slice(4)]);
  const triple = model.solve([], ['mekanism:control_circuit/elite']);
  const quad = model.solve([], ['mekanism:metallurgic_infusing/alloy/atomic']);
  assert.ok(triple.seen.has('mekanism:clump_iron') && !triple.seen.has('mekanism:shard_iron'));
  assert.ok(quad.seen.has('mekanism:shard_iron') && !quad.seen.has('mekanism:alloy_atomic'));
  checkIron(model, [direct[0], ...line.slice(5)], 3);
  checkIron(model, [direct[1], ...line.slice(4)], 4);
});

test('без Generators, реакторов и верхних машин доступны ядро телепортации и полный маршрут ×5', () => {
  const model = graph(coreMods, production);
  complete(model, goals);
  checkIron(model, line, 5);
  for (const id of ['mekanism:chemical_dissolution_chamber', 'mekanism:chemical_washer', 'mekanism:chemical_crystallizer']) {
    assert.ok(!model.solve([], [id]).seen.has('mekanism:crystal_iron'), 'кристалл без ' + id);
  }
});

for (const [reactor, path] of Object.entries(reactors)) {
  test('до Энда доступны ×5, ядро телепортации и запуск только ' + reactor, () => {
    const mods = reactor === 'mekanism' ? allMods : coreMods;
    const model = graph(mods, [...production, ...path], [reactor]);
    complete(model, [...goals, 'start:' + reactor]);
    const raw = {
      powah: ['powah:uraninite_raw'],
      oritech: ['oritech:raw_uranium', 'mekanism:raw_uranium'], // кузня принимает общий тег
      mekanism: ['mekanism:raw_uranium'],
    };
    const fuel = {
      powah: 'powah:smelting/uraninite_from_raw',
      oritech: 'oritech:assembler/uranpelletbasic',
      mekanism: 'mekanism:processing/uranium/fissile_fuel',
    };
    assert.ok(!model.solve(raw[reactor]).seen.has('start:' + reactor), 'запуск без сырья');
    assert.ok(!model.solve([], [fuel[reactor]]).seen.has('start:' + reactor), 'запуск без топлива');
    assert.ok(model.solve(['#c:ores/iron', '#c:nether_stars']).seen.has('start:' + reactor),
      'реактор не должен ждать результата ×5 или победы над Иссушителем');
  });
}

test('обе верхние ветки достижимы с модулем и без него, все генераторы — с модулем', () => {
  const legacy = [...base, ...reactors.oritech, ...reactors.powah, ...upper];
  complete(graph(['oritech', 'powah'], legacy, ['oritech', 'powah']), ['start:oritech', 'start:powah']);
  const together = [...production, ...direct, ...reactors.oritech, ...reactors.powah, ...upper];
  complete(graph(coreMods, together, ['oritech', 'powah']));
  const model = graph(allMods, [...together, ...reactors.mekanism, ...generators], Object.keys(reactors));
  complete(model, [...goals, 'start:oritech', 'start:powah', 'start:mekanism']);
  for (const item of ['create:precision_mechanism', 'create:brass_casing', 'mekanism:raw_osmium']) {
    const { seen } = model.solve([item]);
    for (const target of [...goals, 'mekanism:metallurgic_infuser', 'oritech:machine_core_4',
      'powah:crystal_niotic', 'start:powah', 'start:oritech', 'start:mekanism']) {
      assert.ok(!seen.has(target), target + ' доступен без ' + item);
    }
  }
});

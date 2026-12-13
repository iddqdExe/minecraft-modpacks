import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

const data = new URL('../pack/datapacks/sbs-core/data/', import.meta.url);
const json = path => JSON.parse(readFileSync(new URL(path + '.json', data), 'utf8'));

test('основное железо ниже 16, горная жила заменена скрытой на 16–40', () => {
  for (const [layer, min, max, count] of [['middle', -48, 16, 10], ['upper', 16, 40, 4]]) {
    const placed = json('minecraft/worldgen/placed_feature/ore_iron_' + layer);
    const height = placed.placement.find(p => p.type === 'minecraft:height_range').height;
    assert.equal(height.min_inclusive.absolute, min);
    assert.equal(height.max_inclusive.absolute, max);
    assert.equal(placed.placement.find(p => p.type === 'minecraft:count').count, count);
    assert.equal(placed.feature, layer === 'middle' ? 'minecraft:ore_iron' : 'sbs_core:buried_iron');
  }
  const buried = json('sbs_core/worldgen/feature/buried_iron');
  assert.equal(buried.discard_chance_on_air_exposure, 1);
  assert.equal(buried.size, 9);
  assert.equal(buried.targets[0].state, 'minecraft:iron_ore');
});

test('замена руд применяется последней ко всем пулам, в том числе со встроенными процессорами', () => {
  const modifier = json('sbs_core/lithostitched/worldgen_modifier/no_structure_ores');
  assert.equal(modifier.type, 'lithostitched:set_pool_element_processors');
  // В этих пространствах имён встречаются встроенные списки, в том числе у лагеря MVS.
  assert.equal(modifier.template_pools.type, 'lithostitched:regex');
  const inline = new RegExp('^' + modifier.template_pools.pattern + '$');
  for (const ns of ['mvs', 'minecraft', 'stellarity', 'aether_ii']) assert.match(ns + ':village/start', inline);
  const named = json('sbs_core/lithostitched/worldgen_modifier/no_ores_named_lists');
  assert.equal(named.type, 'lithostitched:add_processor_list_processors');
  assert.equal(named.processor_lists.type, 'lithostitched:regex');
  const targets = new RegExp('^' + named.processor_lists.pattern + '$');
  assert.doesNotMatch(modifier.processor_list, targets, 'нельзя добавить ссылку на список в него самого');
  for (const id of ['minecraft:empty', 'nova_structures:cave_chambers', 'explorify:ruins_house_processor',
    'kaisyn:village/street_romanian', 'mvs:cathedral']) assert.match(id, targets);
  assert.deepEqual(named.processors, [{
    processor_type: 'lithostitched:reference', processor_lists: [modifier.processor_list],
  }]);
  assert.equal(modifier.append, true);
  assert.equal(modifier.processor_list, 'sbs_core:no_structure_ores');
  const [swap] = json('sbs_core/worldgen/processor_list/no_structure_ores').processors;
  assert.equal(swap.processor_type, 'lithostitched:block_swap');
  const ores = ['coal', 'iron', 'copper', 'gold', 'lapis', 'emerald', 'redstone', 'diamond'];
  for (const name of ores) {
    assert.equal(swap.blocks[`minecraft:${name}_ore`], 'minecraft:stone');
    assert.equal(swap.blocks[`minecraft:deepslate_${name}_ore`], 'minecraft:deepslate');
  }
  assert.equal(swap.blocks['minecraft:nether_quartz_ore'], 'minecraft:netherrack');
  assert.equal(swap.blocks['minecraft:nether_gold_ore'], 'minecraft:netherrack');
  assert.equal(swap.blocks['oritech:endstone_platinum_ore'], 'minecraft:end_stone');
  assert.equal(swap.blocks['create:deepslate_zinc_ore'], 'minecraft:deepslate');
});

test('валуны Oritech над ресурсными узлами не дают руду, сами узлы сохранены', () => {
  for (const kind of ['common', 'other', 'rare']) {
    const feature = json('oritech/worldgen/feature/resource_node_' + kind);
    assert.deepEqual(feature.boulderOres, [{ block: 'minecraft:deepslate' }]);
    assert.ok(feature.nodeOres.length > 0);
    assert.equal(feature.nodeSize, 6);
  }
});

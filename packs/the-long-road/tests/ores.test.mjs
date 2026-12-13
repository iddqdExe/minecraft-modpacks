import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { test } from 'node:test';

const root = fileURLToPath(new URL('../pack/datapacks/sbs-core/', import.meta.url));
const json = path => JSON.parse(readFileSync(join(root, 'data', path + '.json'), 'utf8'));
const both = metal => [metal + '_ore', 'deepslate_' + metal + '_ore'];
const vanilla = ['coal', 'diamond', 'emerald', 'lapis', 'redstone'].flatMap(both);

test('тег без опыта содержит все руды с ненулевой выдачей в 26.3', () => {
  const values = json('sbs_core/tags/block/no_block_experience').values.map(v => v.id ?? v);
  const expected = [
    ...[...vanilla, 'nether_gold_ore', 'nether_quartz_ore'].map(id => 'minecraft:' + id),
    ...both('fluorite').map(id => 'mekanism:' + id),
    'aether_ii:holystone_quartz_ore',
    ...['ambrosium', 'glint', 'zanite'].flatMap(id =>
      [`aether_ii:${id}_ore`, `aether_ii:undershale_${id}_ore`]),
  ];
  for (const id of expected) assert.ok(values.includes(id), id);
});

test('без чар одна медь, с Удачей формула руды, с Шёлковым касанием сам блок', () => {
  for (const block of both('copper')) {
    const table = json('minecraft/loot_table/blocks/' + block);
    assert.deepEqual(table.pools, [{
      rolls: 1, entries: [{ type: 'minecraft:alternatives', children: [
        { type: 'minecraft:item', condition: 'minecraft:tool/can_silk_touch', name: 'minecraft:' + block },
        { type: 'minecraft:item', name: 'minecraft:raw_copper', modifier: [
          { type: 'minecraft:apply_bonus', enchantment: 'minecraft:fortune', formula: 'minecraft:ore_drops' },
          { type: 'minecraft:explosion_decay' },
        ] },
      ] }],
    }]);
  }
});

test('одинаковые выходы железа и меди на каждом этапе Create и Oritech', () => {
  for (const path of [
    'sbs_core/recipe/milling/raw_iron',
    ...['iron_ore', 'deepslate_iron_ore', 'raw_iron', 'raw_iron_block'].map(name => 'create/recipe/crushing/' + name),
    ...['pulverizer/raw', 'pulverizer/ore', 'fragment_forge/raw', 'fragment_forge/ore',
      'centrifuge/clump', 'centrifuge/fluid/clump', 'centrifuge/fluid/clumpacid', 'refinery/rawsheol']
      .map(stage => 'oritech/recipe/' + stage + '/iron'),
  ]) {
    assert.deepEqual(json(path.replace('iron', 'copper')), JSON.parse(JSON.stringify(json(path)).replaceAll('iron', 'copper')), path);
  }
});

const nugget = 'create:experience_nugget';
const recipes = readdirSync(root, { recursive: true }).map(path => path.replaceAll('\\', '/'))
  .filter(path => /(^|\/)data\/[^/]+\/recipe\/.+\.json$/.test(path));

test('все источники самородка опыта Create Fly 6.0.9-3 перекрыты', () => {
  for (const path of recipes) assert.ok(!readFileSync(join(root, path), 'utf8').includes(nugget), path);
  const metals = ['copper', 'gold', 'iron', 'zinc'];
  for (const block of [...vanilla, ...metals.flatMap(both), ...metals.flatMap(m => ['raw_' + m, 'raw_' + m + '_block']),
    'nether_gold_ore', 'nether_quartz_ore', 'gilded_blackstone']) {
    assert.ok(json('create/recipe/crushing/' + block).results.length, block);
  }
  for (const name of ['experience_block', 'experience_nugget_from_block']) {
    for (const dir of ['recipe', 'advancement/recipes/misc']) {
      const file = json(`create/${dir}/crafting/materials/${name}`);
      assert.deepEqual(file['fabric:load_conditions'], [{ condition: 'fabric:false' }]);
    }
  }
});

// С комплектом модов проверяем и новые рецепты вне известного списка. Как и check-datapack, используем unzip.
const mods = process.env.TLR_MODS;
test('в jar комплекта нет неперекрытого рецепта с самородком опыта', { skip: !mods && 'укажите TLR_MODS' }, () => {
  const jars = readdirSync(mods).filter(name => name.endsWith('.jar'));
  assert.ok(jars.some(name => name.startsWith('create-fly-')));
  const overrides = new Set(recipes.filter(path => path.startsWith('data/')));
  for (const jar of jars) {
    const file = join(mods, jar);
    const unzip = (...args) => execFileSync('unzip', args, { encoding: 'utf8', maxBuffer: 1 << 28 });
    const files = unzip('-Z1', file).split(/\r?\n/).filter(path => /^data\/[^/]+\/recipe\/.+\.json$/.test(path));
    const active = files.filter(path => !overrides.has(path));
    // Группы явных путей работают и с unzip из Git Bash, где маска не проходит через подкаталоги.
    for (let i = 0; i < active.length; i += 100) {
      const group = active.slice(i, i + 100);
      if (unzip('-p', file, ...group).includes(nugget)) {
        const bad = group.filter(path => unzip('-p', file, path).includes(nugget));
        assert.deepEqual(bad, [], jar);
      }
    }
  }
});

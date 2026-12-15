import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { join, relative } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';

const pack = new URL('../pack/', import.meta.url);
const read = file => readFileSync(new URL(file, pack), 'utf8');
const json = file => JSON.parse(read(file));
const core = 'datapacks/sbs-core/';
const lives = name => read(`datapacks/shared-lives/data/sbs_lives/function/${name}.mcfunction`);

test('сон разрешён, подсказки выключены только по умолчанию, дальность 16/10', () => {
  assert.equal(json('config/smithing_progression-server.json').allow_sleeping, true);
  assert.equal(json('config/smithing_progression-client.json').gameplayTips, false);
  for (const file of ['config/smithing_progression-client.json', 'options.txt']) {
    const entry = read('index.toml').split('[[files]]').find(row => row.includes(`file = "${file}"`));
    assert.match(entry, /^preserve = true$/m);
  }
  assert.match(read('options.txt'), /^renderDistance:16$/m);
  assert.match(read('options.txt'), /^simulationDistance:10$/m);
});

test('O открывает Aetherium, Ctrl+O переключает JEI, друзья Essential без клавиши', () => {
  const options = read('options.txt').split('\n');
  for (const [key, value] of Object.entries({
    'key_key.friends': 'key.keyboard.unknown',
    'key_key.aetherium.shader_settings': 'key.keyboard.o',
    'key_key.jei.toggleOverlay': 'key.keyboard.o',
    'jei_modifiers_key.jei.toggleOverlay': '192'
  })) {
    assert.deepEqual(options.filter(line => line.startsWith(key + ':')), [key + ':' + value]);
  }
});

test('версии клиентской заплатки, Aetherium и отдельного шейдерпака согласованы', () => {
  const compat = read('mods/modpacks-compat.pw.toml');
  assert.match(compat, /^filename = "modpacks-compat-1\.2\.0\+26\.3\.jar"$/m);
  assert.match(compat, /\/modpacks-compat-1\.2\.0%2B26\.3\/modpacks-compat-1\.2\.0%2B26\.3\.jar"/);
  for (const [file, name] of [
    ['mods/aetherium-vulkan-shader-mod.pw.toml', 'aetherium-0.1.4-mc26.3-fabric.jar'],
    ['shaderpacks/ethereal-vulkan-shader.pw.toml', 'Ethereal1.0.2.zip']
  ]) {
    const meta = read(file);
    assert.ok(meta.includes(`filename = "${name}"`));
    assert.match(meta, /^mode = "metadata:curseforge"$/m);
    assert.match(meta, /^side = "client"$/m);
  }
});

test('клиент использует модели EMF без быстрой записи вершин через Sodium', () => {
  assert.match(read('mods/entity-model-features.pw.toml'), /^side = "client"$/m);
  const emf = json('config/entity_model_features.json');
  assert.equal(emf.sodiumFastVertexWriting, false);
  assert.equal(emf.allowedCEM, 'ALL');
  assert.equal(emf.renderModeChoice, 'NORMAL');
  assert.deepEqual(emf.modelsNamesDisabled, []);
});

test('шесть кремнёвых инструментов собираются из навершия, двух палок и любой нити в 2×2', () => {
  for (const tool of ['axe', 'pickaxe', 'hoe', 'shovel', 'sword', 'spear']) {
    const id = `smithing_progression:flint_${tool}`;
    const recipe = json(`${core}data/smithing_progression/recipe/flint_${tool}.json`);
    assert.equal(recipe.type, 'minecraft:crafting_shaped');
    assert.deepEqual(recipe.pattern, ['HT', 'ST']);
    assert.deepEqual(recipe.key, { H: id + '_head', T: 'minecraft:stick', S: '#c:strings' });
    assert.equal(recipe.result.id, id);
  }
});

test('рецепт кремнёвого инструмента открывается в книге инвентаря при получении навершия', () => {
  for (const tool of ['axe', 'pickaxe', 'hoe', 'shovel', 'sword', 'spear']) {
    const id = 'smithing_progression:flint_' + tool;
    const unlock = json(`${core}data/sbs_core/advancement/recipes/tools/flint_${tool}.json`);
    assert.equal(unlock.criteria.has_head.trigger, 'minecraft:inventory_changed');
    assert.deepEqual(unlock.criteria.has_head.conditions.items, [{ items: id + '_head' }]);
    assert.deepEqual(unlock.rewards, { recipes: [id] });
    assert.equal(unlock.display, undefined);
  }
});

test('shared-lives включён в синхронизацию и совпадает с исходником хаба', () => {
  const source = new URL('../../../datapacks/shared-lives/', import.meta.url);
  const copy = new URL('datapacks/shared-lives/', pack);
  const files = dir => readdirSync(dir, { recursive: true, withFileTypes: true })
    .filter(entry => entry.isFile())
    .map(entry => relative(fileURLToPath(dir), join(entry.parentPath, entry.name)).replaceAll('\\', '/'))
    .sort();
  const expected = files(source).filter(name => !name.endsWith('.md'));
  assert.deepEqual(files(copy), expected);
  for (const name of expected) {
    assert.ok(readFileSync(new URL(name, source)).equals(readFileSync(new URL(name, copy))), name);
  }
  assert.match(read('../datapacks.txt'), /^shared-lives\s*(?:#.*)?$/m);
});

test('игрок учитывается один раз, выход из сети не равен выбыванию', () => {
  const tick = lives('tick');
  assert.match(tick, /as @a\[tag=!sbs_lives.out,tag=!sbs_lives.counted\] run function sbs_lives:register/);
  assert.ok(tick.indexOf('sbs_lives:register') < tick.indexOf('sbs_lives:on_death'));
  assert.match(lives('register'), /^scoreboard players add #alive sbs_lives 1$/m);
  assert.match(lives('register'), /^tag @s add sbs_lives.counted$/m);
  assert.match(lives('eliminate'), /remove #alive sbs_lives 1/);
  assert.match(lives('eliminate'), /tag @s remove sbs_lives.counted/);
  assert.match(lives('revive'), /^function sbs_lives:restore$/m);
  assert.match(lives('restore'), /^function sbs_lives:register$/m);
  assert.match(tick, /if score #alive sbs_lives matches 0 run function sbs_lives:game_over/);
  assert.doesNotMatch(tick, /unless entity @a.*game_over/);
});

test('только первые врата эпохи пополняют жизни, об этом знают обе главы книги', () => {
  const set = read(core + 'data/sbs_core/function/era/set.mcfunction');
  const guard = set.indexOf('$execute if score #world sbs_core.era matches $(n).. run return 0');
  const advance = set.indexOf('$scoreboard players set #world sbs_core.era $(n)');
  assert.ok(guard >= 0 && guard < advance && advance < set.indexOf('function sbs_lives:refill'));
  assert.equal(set.match(/function sbs_lives:refill/g)?.length, 1);
  assert.match(lives('init'), /^scoreboard players set #max sbs_lives 5$/m);
  for (const [era, id] of [[0, 'welcome'], [7, 'echo']]) {
    const { quests } = json(`config/corerpg_quests/book/chapters/era_${era}.json`);
    const quest = quests.find(q => q.id === `e${era}/${id}`);
    assert.match(quest.description.join(' '), /Закрытие эпохи восстанавливает все 5 жизней и возвращает выбывших/);
  }
});

test('победа сразу отмечает дракона, даже если рядом с фонтаном никого нет', () => {
  const victory = read(core + 'dragon/data/sbs_core/function/dragon/victory.mcfunction');
  assert.match(victory, /^scoreboard players set #dragon sbs_core.era 1$/m);
});

test('у Экзотического Ока нет рецепта в JEI и связанного достижения рецепта', () => {
  for (const dir of ['recipe', 'advancement/recipes']) {
    const removed = json(`${core}data/endrem/${dir}/exotic_eye.json`);
    assert.deepEqual(removed['fabric:load_conditions'], [{ condition: 'fabric:false' }]);
  }
});

test('End Remastered закреплён вместе с шестнадцатью Оками', () => {
  const dir = 'config/EndRemastered-Fabric/';
  const config = json(dir + 'endrem.json');
  for (const key of ['USE_EYE_OF_ENDER', 'THROW_EYE_OF_ENDER', 'FRAME_HAS_RANDOM_EYE']) {
    assert.equal(config[key], false);
  }
  const eyes = readdirSync(new URL(dir + 'Eyes/', pack));
  assert.equal(eyes.length, 16);
  for (const file of eyes) assert.equal(json(dir + 'Eyes/' + file).id + '.json', file);
});

test('Punchy уступает обе руки анимации ремонта Smithing', () => {
  const config = json('config/punchy/punchy_config.json');
  assert.notEqual(config.enableMod, false);
  for (const name of ['axe', 'pickaxe', 'sword', 'shovel', 'hoe', 'spear', 'hammer']) {
    assert.ok(config.itemBlacklist.includes('*:*_' + name));
  }
  for (const id of json('config/smithing_progression-server.json').grindstone_repairable_gear.extras) {
    assert.ok(config.itemBlacklist.includes(id), id);
  }
  for (const id of config.itemBlacklist) assert.equal(config.blacklistApplyDualHanded[id], true, id);
});

test('оба модуля Mekanism закреплены для клиента и сервера в одном релизе хаба', () => {
  const version = '10.8.0-alpha.fabric.3';
  const base = 'https://github.com/iddqdExe/minecraft-modpacks/releases/download/mekanism-' + version;
  for (const [slug, prefix, sha256] of [
    ['mekanism', 'mekanism-fabric', 'bcc1a99223a379418bae46ee9becd81515f2df4e32ccb44c363113a55879a54b'],
    ['mekanism-generators', 'mekanism-generators', '1b21de0f411943e019d2107534cb5b192b67d2dbd60e20196aa3e451d13e1d41']
  ]) {
    const path = `mods/${slug}.pw.toml`;
    const filename = `${prefix}-${version}.jar`;
    const lines = read(path).split('\n');
    for (const [key, value] of Object.entries({
      filename, side: 'both', url: `${base}/${filename}`, 'hash-format': 'sha256', hash: sha256
    })) assert.ok(lines.includes(`${key} = "${value}"`), path + ' ' + key);
    assert.equal(read('index.toml').split(`file = "${path}"`).length, 2);
    assert.ok(!read('index.toml').includes(`file = "mods/${filename}"`));
  }
});

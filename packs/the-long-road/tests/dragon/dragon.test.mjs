import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync, statSync } from 'node:fs';
import { createHash } from 'node:crypto';

const pack = new URL('../../pack/', import.meta.url);
const root = new URL('datapacks/sbs-core/', pack);
const overlay = new URL('dragon/data/', root);
const read = file => readFileSync(file, 'utf8');
const sha = file => createHash('sha256').update(readFileSync(file)).digest('hex');
const files = () => readdirSync(overlay, { recursive: true })
  .map(file => file.replaceAll('\\', '/')).filter(file => statSync(new URL(file, overlay)).isFile());

test('Совместимость активна только для пары модов', () => {
  const entries = JSON.parse(read(new URL('pack.mcmeta', root)))['fabric:overlays'].entries;
  const pair = entries.filter(entry => entry.directory === 'dragon');
  assert.equal(pair.length, 1);
  assert.deepEqual(pair[0].condition, {
    condition: 'fabric:all_mods_loaded', values: ['stellarity', 'mr_true_ending']
  });
});

test('Сохраняются основной цикл, мир, структуры, таблицы и достижения Stellarity', () => {
  assert.deepEqual(files().filter(f => !f.startsWith('sbs_core/')).sort(), [
    'stellarity/function/entity/dragon/attacks/cloud_voided.mcfunction',
    'stellarity/function/entity/dragon/butcher/scheduled.mcfunction',
    'stellarity/function/entity/dragon/butcher/setup.mcfunction',
    'stellarity/function/post_gen/remove_crystals.mcfunction',
    'stellarity/function/structure/exit_portal/main.mcfunction',
    'stellarity/worldgen/placed_feature/dragons_den/end_spike/ring.json',
    'true_ending/function/boss/laser/hit_entity.mcfunction'
  ]);
  assert.equal(JSON.parse(read(new URL('stellarity/worldgen/placed_feature/dragons_den/end_spike/ring.json', overlay))).feature,
    'minecraft:end_spike');
});

test('Оверлей не заслоняет загрузку правил самой сборки', () => {
  const tag = JSON.parse(read(new URL('data/minecraft/tags/function/load.json', root)));
  assert.ok(tag.values.includes('sbs_core:load'));
  assert.ok(tag.values.some(entry => entry.id === 'sbs_core:dragon/load' && entry.required === false));
  assert.ok(!files().includes('minecraft/tags/function/load.json'));
});

test('Отключённые обработчики не исполняют команд даже при отложенном вызове', () => {
  for (const name of ['entity/dragon/butcher/setup', 'entity/dragon/butcher/scheduled',
    'entity/dragon/attacks/cloud_voided', 'post_gen/remove_crystals']) {
    const body = read(new URL('stellarity/function/' + name + '.mcfunction', overlay));
    assert.equal(body.replace(/^\s*#.*$/gm, '').trim(), '', name);
  }
});

test('Блоки, построенные над порталом, не мешают выдаче наград', () => {
  const marker = read(new URL('stellarity/function/structure/exit_portal/main.mcfunction', overlay));
  assert.match(marker, /if block ~1 ~-1 ~1 (?:minecraft:)?end_portal run function sbs_core:dragon\/victory/);
});

test('Packwiz индексирует оверлей и его условие без изменения байтов', () => {
  const index = new URL('index.toml', pack);
  assert.ok(read(new URL('pack.toml', pack)).includes('hash = "' + sha(index) + '"'));
  const manifest = read(index);
  for (const path of ['pack.mcmeta', 'data/minecraft/tags/function/load.json', ...files().map(f => 'dragon/data/' + f)]) {
    const file = new URL(path, root);
    assert.ok(!read(file).startsWith('\uFEFF') && !read(file).includes('\r'), path);
    assert.ok(manifest.includes('file = "datapacks/sbs-core/' + path + '"\nhash = "' + sha(file) + '"'), path);
  }
});

test('на «Сложно» лазер снимает 24 HP без брони до и после первой победы', () => {
  const path = 'true_ending/function/boss/laser/hit_entity.mcfunction';
  const lines = read(new URL(path, overlay)).split('\n').filter(line => line.includes('damage @s'));
  const hit = amount => `damage @s ${amount} true_ending:mob_attack_pierce_shield by @e[sort=nearest,limit=1,type=ender_dragon]`;
  const late = 'execute if dimension minecraft:the_end if score #dragon sbs_core.era matches 1 if predicate sbs_core:era_8/enabled run return run ';
  const base = Number(lines[1].match(/damage @s ([\d.]+)/)[1]);
  assert.deepEqual(lines, [
    'execute unless entity @s[type=player] run return run ' + hit(24),
    late + hit(base),
    hit(16)
  ]);
  const f = Math.fround;
  let factor = 1;
  for (let slot = 0; slot < 4; slot++) factor = f(factor + f(0.18));
  assert.equal(f(f(f(base) * 1.5) * factor), 24);
  assert.equal(16 * 1.5, 24);
  assert.deepEqual(files().filter(file => file.startsWith('true_ending/')), [path]);
});

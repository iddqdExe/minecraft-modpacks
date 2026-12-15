import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

const commands = name => readFileSync(new URL(
  `../../datapacks/shared-lives/data/sbs_lives/function/${name}.mcfunction`, import.meta.url
), 'utf8').split(/\r?\n/).filter(line => line && !line.startsWith('#'));

test('пополнение возвращает весь пул и выбывших, платное возрождение списывает ровно одну жизнь', () => {
  const refill = commands('refill');
  assert.deepEqual(refill.slice(0, 3), [
    'execute if score #over sbs_lives matches 1 run return 0',
    'scoreboard players operation #pool sbs_lives = #max sbs_lives',
    'scoreboard players add #refill sbs_lives 1'
  ]);
  assert.ok(refill.includes('execute as @a[tag=sbs_lives.out] run function sbs_lives:restore'));
  const restore = commands('restore');
  const tp = restore.findIndex(s => s.includes('tp @s @r[tag=!sbs_lives.out,gamemode=!spectator]'));
  const back = restore.indexOf('tag @s remove sbs_lives.out');
  assert.ok(tp >= 0 && tp < back && back < restore.indexOf('function sbs_lives:register'));
  assert.ok(restore.includes('gamemode survival @s'));
  assert.deepEqual(restore.filter(s => s.includes('sbs_lives:register')), ['function sbs_lives:register']);
  assert.doesNotMatch([...refill, ...restore].join('\n'), /players (remove|set|add) #pool/);
  assert.deepEqual(commands('revive').slice(-2), [
    'scoreboard players remove #pool sbs_lives 1', 'function sbs_lives:restore'
  ]);
});

test('после входа срабатывает только пропущенное пополнение, в том числе в старом мире', () => {
  assert.ok(commands('load').includes('scoreboard players add #refill sbs_lives 0'));
  assert.ok(commands('eliminate').includes('scoreboard players operation @s sbs_lives = #refill sbs_lives'));
  const tick = commands('tick').find(s => s.endsWith('run function sbs_lives:restore'));
  assert.equal(tick, 'execute if score #over sbs_lives matches 0 if score #refill sbs_lives matches 1.. as @a[tag=sbs_lives.out] unless score @s sbs_lives >= #refill sbs_lives run function sbs_lives:restore');
  assert.ok(commands('restore').some(s => s.includes('run function sbs_lives:to_anchor with storage sbs_lives:gate anchor')));
  assert.deepEqual(commands('to_anchor'), ['$execute in $(dimension) run tp @s $(x) $(y) $(z)']);
});

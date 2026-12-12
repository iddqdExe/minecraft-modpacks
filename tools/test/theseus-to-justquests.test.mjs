// Тесты переноса квестов Theseus (сборка друга) в формат JustQuests. Запуск: node --test tools/test/
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { convertQuest } from '../theseus-to-justquests.mjs';

const base = (over = {}) => ({
  display: {
    icon: { type: 'theseus:item', item: 'primity:cast_iron_ingot' },
    title: 'Чугун — секрет выплавки железа',
    subtitle: 'Механика Primity',
    description: ['Первая строка.', 'Вторая строка.'],
    groups: {},
  },
  dependencies: ['e0_stone_furnace'],
  tasks: { cast: { type: 'theseus:item', item: 'primity:cast_iron_ingot', amount: 18, collection: 'automatic' } },
  rewards: { xp: { type: 'theseus:xp', xptype: 'points', amount: 40 } },
  ...over,
});

test('заголовок, описание из подзаголовка и строк, иконка', () => {
  const { quest } = convertQuest(base());
  assert.equal(quest.title, 'Чугун — секрет выплавки железа');
  assert.equal(quest.description, 'Механика Primity\nПервая строка.\nВторая строка.');
  assert.equal(quest.icon, 'primity:cast_iron_ingot');
});

test('зависимости становятся requires, пустые — поля нет', () => {
  assert.deepEqual(convertQuest(base()).quest.requires, ['e0_stone_furnace']);
  assert.equal('requires' in convertQuest(base({ dependencies: [] })).quest, false);
});

test('предмет automatic — have_item, количество по умолчанию 1', () => {
  assert.deepEqual(convertQuest(base()).quest.objectives,
    [{ type: 'justquests:have_item', item: 'primity:cast_iron_ingot', count: 18 }]);
  const one = convertQuest(base({ tasks: { t: { type: 'theseus:item', item: 'minecraft:furnace', collection: 'automatic' } } }));
  assert.deepEqual(one.quest.objectives, [{ type: 'justquests:have_item', item: 'minecraft:furnace', count: 1 }]);
});

test('предмет со сдачей — submit_item', () => {
  const r = convertQuest(base({ tasks: { t: { type: 'theseus:item', item: 'minecraft:flint', amount: 6, collection: 'submit' } } }));
  assert.deepEqual(r.quest.objectives, [{ type: 'justquests:submit_item', item: 'minecraft:flint', count: 6 }]);
});

test('смена измерения — visit_dimension', () => {
  const r = convertQuest(base({ tasks: { n: { type: 'theseus:changed_dimension', from: 'minecraft:overworld', to: 'minecraft:the_nether' } } }));
  assert.deepEqual(r.quest.objectives, [{ type: 'justquests:visit_dimension', dimension: 'minecraft:the_nether' }]);
});

test('check — без цели и с предупреждением', () => {
  const r = convertQuest(base({ tasks: { c: { type: 'theseus:check' } } }));
  assert.deepEqual(r.quest.objectives, []);
  assert.ok(r.warnings.some((w) => w.includes('check task needs a manual objective')));
});

test('опыт в очках — justquests:xp, в уровнях — предупреждение', () => {
  assert.deepEqual(convertQuest(base()).quest.rewards, [{ type: 'justquests:xp', amount: 40 }]);
  const lv = convertQuest(base({ rewards: { x: { type: 'theseus:xp', xptype: 'levels', amount: 3 } } }));
  assert.ok(lv.warnings.some((w) => w.includes('levels')));
});

test('команда отброшена с предупреждением', () => {
  const r = convertQuest(base({ rewards: {
    xp: { type: 'theseus:xp', xptype: 'points', amount: 60 },
    cmd: { type: 'theseus:command', command: 'chapters add @a gradual_tech:era_1' },
  } }));
  assert.deepEqual(r.quest.rewards, [{ type: 'justquests:xp', amount: 60 }]);
  assert.ok(r.warnings.some((w) => w.includes('command reward dropped')));
});

test('неизвестные типы цели и награды — предупреждение с типом', () => {
  const r = convertQuest(base({
    tasks: { k: { type: 'theseus:kill_entity', entity: 'minecraft:zombie' } },
    rewards: { i: { type: 'theseus:item', item: 'minecraft:bread' } },
  }));
  assert.ok(r.warnings.some((w) => w.includes('theseus:kill_entity')));
  assert.ok(r.warnings.some((w) => w.includes('theseus:item')));
});

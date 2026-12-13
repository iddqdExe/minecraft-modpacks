import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { checkQuests, loadBook, validateBook } from '../check-quests.mjs';

const pack = fileURLToPath(new URL('../../packs/the-long-road/pack/', import.meta.url));
const dir = pack + 'config/corerpg_quests/book';
const original = loadBook(dir);
const q = (doc, i, name) => doc.chapters[i].quests.find(x => x.id === 'e' + i + '/' + name);
const first = doc => q(doc, 0, 'sticks');
const gate = doc => q(doc, 0, 'gate');
const xp = quest => quest.rewards.find(r => r.type === 'xp');
const command = doc => gate(doc).rewards.find(r => r.type === 'command');

test('чтение книги от корня пакета, папки книги и прежнего пути датапака', () => {
  for (const root of [dir, pack, pack + 'datapacks/sbs-core']) assert.deepEqual(checkQuests(root), []);
  assert.ok(checkQuests(pack + 'missing').length);
});

const cases = [
  ['нет русской подписи', d => { delete first(d).tasks[0].title; }, /подпись/],
  ['отсутствующее количество на карте', d => { first(d).tasks[0].title = 'Палка'; }, /стопк/],
  ['последовательные цели в главе', d => { d.chapters[0].require_sequential_tasks = 'true'; }, /require_sequential_tasks/],
  ['последовательные цели врат', d => { gate(d).require_sequential_tasks = 'true'; }, /require_sequential_tasks/],
  ['скрытая инструкция', d => { gate(d).hide_text_until_complete = 'true'; }, /hide_text_until_complete/],
  ['невидимые пути', d => { d.chapters[1].default_hide_dependency_lines = true; }, /default_hide_dependency_lines/],
  ['пропал ромб врат', d => { delete gate(d).shape; }, /форма/],
  ['ветка отмечена кругом', d => { q(d, 7, 'echo').shape = 'circle'; }, /форма/],
  ['повтор предка', d => { first(d).dependencies.push('e0/welcome'); }, /повтор/],
  ['потеря главы', d => d.chapters.pop(), /глав/],
  ['неверный порядок', d => d.book.chapter_order.reverse(), /порядок/],
  ['повтор ID между главами', d => { first(d).tasks[0].id = q(d, 9, 'finish').rewards[0].id; }, /повтор/],
  ['недопустимый ID', d => { first(d).tasks[0].id = 'a:b'; }, /ID/],
  ['текст старого порта', d => first(d).description.push('Главы JustQuests'), /текст/],
  ['наложение значков', d => { const a = first(d); Object.assign(gate(d), { x: a.x, y: a.y }); }, /координат/],
  ['пустые цели', d => { first(d).tasks = []; }, /задач/],
  ['неизвестный тип', d => { first(d).tasks[0].type = 'bogus'; }, /тип/],
  ['подмена условия фильтром', d => { first(d).tasks[0].filter = '@minecraft'; }, /filter/],
  ['расходование предмета', d => { first(d).tasks[0].consume_items = 'true'; }, /consume_items/],
  ['нулевой размер стопки', d => { first(d).tasks[0].count = 0; }, /count/],
  ['несуществующая нить', d => { first(d).tasks[0].item = 'smithing_progression:fiber_string'; }, /недоступ/],
  ['неизвестное достижение', d => { q(d, 7, 'five').tasks[0].advancement = 'sbs_core:lost'; }, /реестр/],
  ['нет ссылки', d => { first(d).dependencies = ['e0/missing']; }, /зависимость/],
  ['цикл', d => { first(d).dependencies = ['e0/gate']; }, /цикл/],
  ['старт мимо врат', d => { q(d, 1, 'fire').dependencies = []; }, /e0\/gate/],
  ['ссылка вперёд', d => { q(d, 0, 'hoe').dependencies.push('e1/gate'); }, /другую эпоху/],
  ['добровольная задача обязательна', d => gate(d).dependencies.push('e0/hoe'), /ветк/],
  ['незакрытая линия', d => { gate(d).dependencies = ['e0/axe']; }, /пропущен/],
  ['пропущены врата', d => { gate(d).id = 'e0/no_gate'; }, /врата/],
  ['короткий путь по одной цели', d => { gate(d).dependency_mode = 'one_completed'; }, /dependency_mode/],
  ['отключена последовательность глав', d => { d.book.progression_mode = 'flexible'; }, /progression_mode/],
  ['режим главы', d => { d.chapters[2].progression_mode = 'flexible'; }, /progression_mode/],
  ['повторная награда', d => { gate(d).repeatable = true; }, /repeatable/],
  ['дублирующая команда', d => { gate(d).completion_command = command(d).command; }, /completion_command/],
  ['лишняя команда', d => { first(d).rewards.push({ ...command(d), id: 'more' }); }, /команд/],
  ['нет команды', d => { gate(d).rewards = gate(d).rewards.filter(r => r.type !== 'command'); }, /команд/],
  ['чужая функция', d => { command(d).command = 'function sbs_core:era/open_9'; }, /open_1/],
  ['лишние права', d => { command(d).permission_level = 4; }, /permission_level/],
  ['десятые врата', d => { q(d, 9, 'finish').rewards.push({ ...command(d), id: 'extra' }); }, /команд/],
  ['опыт всей партии один раз', d => { xp(first(d)).team_reward = 'true'; }, /team_reward/],
  ['еда одному', d => { gate(d).rewards.find(r => r.item === 'minecraft:bread').team_reward = 'true'; }, /team_reward/],
  ['предмет дважды', d => { gate(d).rewards.find(r => r.item === 'minecraft:string').team_reward = 'false'; }, /team_reward/],
  ['ручная выдача', d => { xp(first(d)).autoclaim = 'disabled'; }, /autoclaim/],
  ['отключение всех выдач', d => { d.book.suppress_all_autoclaim = true; }, /suppress_all_autoclaim/],
  ['обход развития', d => { gate(d).rewards.find(r => r.item).item = 'minecraft:diamond'; }, /награда/],
  ['опыт в уровнях', d => { xp(first(d)).type = 'xp_levels'; }, /тип/],
  ['отклонение на очко', d => { xp(first(d)).xp++; }, /бюджет/],
  ['доля врат', d => { xp(gate(d)).xp--; xp(first(d)).xp++; }, /20 %/],
  ['половина среднего', d => { xp(q(d, 7, 'echo')).xp--; }, /ветк/],
  ['не хватает побочных заданий', d => { d.chapters[0].quests = d.chapters[0].quests.filter(x => !x.optional); }, /объём/],
];
for (const [name, change, error] of cases) test(name, () => {
  const d = structuredClone(original);
  change(d);
  assert.match(validateBook(d).join('\n'), error);
});

test('правила удаления проверяются и для значка, и для цели, и для награды', () => {
  const errors = checkQuests(dir, { removed: ['minecraft:stick', 'minecraft:bread', original.chapters[0].icon] });
  for (const part of ['icon', 'tasks', 'rewards']) assert.ok(errors.some(x => x.includes(part) && x.includes('недоступ')));
});

test('ключи подсказок сверяем с фактическим списком допустимых ID', () => {
  const sample = JSON.parse(readFileSync(dir + '/chapters/era_8.json', 'utf8'));
  const d = structuredClone(original);
  const a = sample.quests.find(x => x.id === 'e8/dragon');
  q(d, 8, 'dragon').icon = a.icon + '_unknown';
  assert.match(validateBook(d).join('\n'), /реестр/);
});

// Факты книги квестов эпох 0–5 против конфигов сборки и модов (находки финального ревью 12.12.2026).
// Запуск из корня хаба: node --test packs/the-long-road/tests/book.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const quests = path.join(here, '..', 'pack', 'datapacks', 'sbs-core', 'data', 'sbs_core', 'justquests', 'quests');
const text = (id) => JSON.parse(fs.readFileSync(path.join(quests, `${id}.json`), 'utf8')).description;

test('меч не обещает открытие после убийств: в сборке sword_combat_unlock = false', () => {
  assert.doesNotMatch(text('era_1/flint_defense'), /убит/);
});

test('печь не разжигают факелом: Primity убирает факелы из поджигателей Ignity', () => {
  assert.doesNotMatch(text('era_1/stone_furnace'), /разжига[а-яё]* факел/i);
  assert.match(text('era_1/stone_furnace'), /огнив/);
});

test('достижение кильна разрешает пользоваться печью, а не открывает её рецепт', () => {
  for (const id of ['era_1/kiln', 'era_1/stone_furnace']) assert.doesNotMatch(text(id), /рецепт[а-яё]* (печи|откро)/, id);
});

test('ступени кирок для руд: золото — железной киркой, алмазы — золотой', () => {
  assert.match(text('era_3/gold_nuggets'), /железн[а-яё]* кирк/i);
  assert.match(text('era_5/diamond_dust'), /золот[а-яё]* кирк/i);
});

test('медная броня — улучшение кожаной (врата 2 требуют полный комплект)', () => {
  assert.match(text('era_2/copper_armor'), /кожан/i);
});

test('приветствие не приписывает другу все квесты глав', () => {
  assert.doesNotMatch(text('era_0/welcome'), /написал WurfilaXDD/);
  assert.match(text('era_0/welcome'), /основаны/);
});

// Глава 6 «Энергия» (эпоха 6): квесты друга по Oritech и Powah под эту сборку.
const era6 = () => fs.readdirSync(path.join(quests, 'era_6')).map((f) => `era_6/${f.replace(/\.json$/, '')}`);

test('глава 6 не ссылается на номера эпох друга (у него Oritech — эпоха 3, Mekanism — 4)', () => {
  for (const id of era6()) assert.doesNotMatch(text(id), /Эпох[а-яё]* [34]\b/, id);
});

test('глава 6: Mekanism ещё не в сборке — о нём только врата', () => {
  for (const id of era6().filter((q) => q !== 'era_6/gate')) assert.doesNotMatch(text(id), /Mekanism/i, id);
});

test('измельчитель — не мультиблок: ядра машин нужны литейной печи, не ему', () => {
  assert.doesNotMatch(text('era_6/pulverizer_foundry'), /измельчител[а-яё]*[^.]*ядр/i);
});

test('джетпак без дронов: дрон-порт — эпоха 7', () => {
  assert.doesNotMatch(text('era_6/jetpack'), /дрон/i);
});

test('руды ×2: 2 пыли с сырого металла и алмазная пыль', () => {
  assert.match(text('era_6/ore_doubling'), /2 пыл/);
  assert.match(text('era_6/ore_doubling'), /алмазн[а-яё]* пыл/i);
});

test('мотор руками — из чугуна и точного механизма', () => {
  assert.match(text('era_6/motor'), /чугун/i);
  assert.match(text('era_6/motor'), /точн[а-яё]* механизм/i);
});

test('врата 5 не обещают главу энергии «вместе с портами»: она уже в книге', () => {
  assert.doesNotMatch(text('era_5/gate'), /появятся в книге вместе с портами/);
  assert.match(text('era_5/gate'), /Эпох[а-яё]* 6 · Энергия/);
});

// Проверка книги The Long Road для Core RPG Quests 1.0.2.
// node tools/check-quests.mjs packs/the-long-road/pack [--registry ids.txt] [--removed файл.json]
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

export const XP_BUDGET = [55, 105, 155, 235, 360, 485, 650, 875, 1100, 1325];
const order = XP_BUDGET.map((_, n) => 'era_' + n);
const keyItems = ['minecraft:string', 'minecraft:torch', 'minecraft:torch', 'minecraft:coal',
  'create:shaft', 'create:electron_tube', 'powah:energy_cable_basic', 'minecraft:compass',
  'minecraft:ender_pearl', 'minecraft:ender_pearl'];
const food = new Set(['minecraft:bread', 'minecraft:baked_potato', 'minecraft:cooked_beef']);
const targets = new Map(Object.entries({
  item: 'item', craft: 'item', advancement: 'advancement', break_block: 'block',
  place_block: 'block', tame: 'entity', structure: 'structure', checkmark: null,
}));
const json = file => JSON.parse(fs.readFileSync(file, 'utf8'));
const registry = file => new Set(fs.readFileSync(file, 'utf8').trim().split(/\r?\n/));
const snapshot = new URL('../packs/the-long-road/tests/quest-ids.txt', import.meta.url);
const positive = x => Number.isSafeInteger(x) && x > 0;
const russian = x => typeof x === 'string' && /[а-яё]/i.test(x);
const list = x => Array.isArray(x) ? x : [];
const gateId = n => 'e' + n + (n === 9 ? '/finish' : '/gate');

export function loadBook(root) {
  const pack = path.basename(path.dirname(path.resolve(root))) === 'datapacks' ? path.resolve(root, '../..') : root;
  const dir = fs.existsSync(path.join(pack, 'book.json')) ? pack : path.join(pack, 'config/corerpg_quests/book');
  const book = json(path.join(dir, 'book.json'));
  const folder = path.join(dir, 'chapters');
  const chapters = fs.readdirSync(folder).filter(f => f.endsWith('.json')).sort().map(f => {
    const chapter = json(path.join(folder, f));
    if (chapter.id + '.json' !== f) throw Error(f + ' не совпадает с ID главы');
    return chapter;
  });
  const rules = path.resolve(dir, '../../reliable_remover');
  const disabled = fs.existsSync(rules) ? fs.readdirSync(rules).filter(f => f.endsWith('.json'))
    .flatMap(file => removedItems(path.join(rules, file))) : [];
  return { book, chapters, disabled };
}

function removedItems(file) {
  return json(file).filter(r => r.action === 'remove').flatMap(r => r.items ?? []);
}

export function validateBook({ book, chapters, disabled = [] }, { removed = [], ids = registry(snapshot) } = {}) {
  const errors = [];
  const fail = (id, msg) => errors.push(id + ' — ' + msg);
  const known = new Set();
  const quests = new Map();
  const banned = new Set([...removed, ...disabled, 'smithing_progression:fiber_string']);
  function register(id) {
    if (typeof id !== 'string' || !/^[a-z0-9_./-]{1,64}$/.test(id)) fail(id, 'неверный ID');
    if (known.has(id)) fail(id, 'повтор ID');
    known.add(id);
  }
  function ref(at, kind, value) {
    if (banned.has(value)) fail(at, 'недоступно ' + value);
    if (!ids.has(kind + ' ' + value)) fail(at, 'нет в реестре ' + kind + ' ' + value);
  }
  function settings(obj, defaults) {
    for (const [k, v] of Object.entries(defaults)) {
      if (Object.hasOwn(obj, k) && obj[k] !== v) fail(obj.id ?? 'book', k + ' должно быть ' + v);
    }
  }
  function tasks(q) {
    if (!list(q.tasks).length) fail(q.id, 'нет задач');
    for (const t of list(q.tasks)) {
      register(t.id);
      if (!targets.has(t.type)) fail(q.id, 'неизвестный тип задачи ' + t.type);
      const key = targets.get(t.type);
      if (key) ref(q.id + '.tasks', key, t[key]);
      if (key === 'item' && !positive(t.count)) fail(t.id, 'неверный count');
      if (!russian(t.title)) fail(t.id, 'нужна русская подпись цели');
      if (key === 'item' && t.count > 1 && !String(t.title).endsWith('×' + t.count)) fail(t.id, 'не указан размер стопки');
      if (['entity', 'block'].includes(key) && !positive(t.value ?? 1)) fail(t.id, 'неверное value');
      settings(t, { filter: '', criterion: '', consume_items: 'false', only_from_crafting: false });
    }
  }
  function rewards(q, n, gate) {
    const rs = list(q.rewards);
    let meals = 0, items = 0, calls = 0;
    const points = rs.filter(r => r.type === 'xp');
    if (points.length !== 1 || !positive(points[0].xp)) fail(q.id, 'нужна одна награда xp в очках');
    for (const r of rs) {
      register(r.id);
      const group = r.type === 'command' || (r.type === 'item' && !food.has(r.item));
      if (r.team_reward !== String(group)) fail(r.id, 'неверный team_reward');
      if (r.autoclaim !== 'enabled') fail(r.id, 'требуется autoclaim');
      if (r.type === 'command') {
        calls++;
        const want = 'function sbs_core:era/open_' + (n + 1);
        if (r.command !== want) fail(r.id, 'команда должна быть ' + want);
        if (r.permission_level !== 2) fail(r.id, 'нужен permission_level 2');
      } else if (r.type === 'item') {
        ref(q.id + '.rewards', 'item', r.item);
        if (!positive(r.count) || r.count > 64 || r.random_bonus) fail(r.id, 'неверный count награды');
        if (food.has(r.item)) meals++;
        else if (gate && r.item === keyItems[n]) items++;
        else fail(r.id, 'недопустимая награда ' + r.item);
      } else if (r.type !== 'xp') fail(r.id, 'неизвестный тип награды');
    }
    if (items !== Number(gate) || meals > 1 || (gate && meals !== 1)) fail(q.id, 'неверные награды врат или еда');
    if (calls !== Number(gate && n < 9)) fail(q.id, 'неверное число команд открытия');
    return points[0]?.xp ?? 0;
  }
  if (chapters.length !== order.length) fail('book', 'ожидается десять глав');
  if (JSON.stringify(book.chapter_order) !== JSON.stringify(order)) fail('book', 'неверный порядок глав');
  settings(book, { progression_mode: 'linear', default_consume_items: false, suppress_all_autoclaim: false,
    disable_gui: false, default_require_sequential_tasks: false });
  for (const [n, ch] of chapters.entries()) {
    register(ch.id);
    if (ch.id !== order[n] || !russian(ch.title)) fail(ch.id, 'имя главы или место в книге');
    ref(ch.id + '.icon', 'item', ch.icon);
    settings(ch, { progression_mode: 'linear', consume_items: 'false', always_invisible: false,
      default_hide_dependency_lines: false, hide_text_until_complete: false, require_sequential_tasks: 'false' });
    const rows = list(ch.quests);
    const required = rows.filter(q => !q.optional).length;
    if (required < 8 || required > 12 || rows.length - required < 4 || rows.length - required > 6)
      fail(ch.id, 'объём главы вне 8–12 и 4–6');
    let sum = 0;
    const positions = new Set();
    for (const q of rows) {
      register(q.id);
      if (!String(q.id).startsWith('e' + n + '/')) fail(q.id, 'ID из другой главы');
      quests.set(q.id, { q, n });
      if (!russian(q.title) || !list(q.description).some(russian) ||
        /justquests|хардлок|chapters|simplekiln|emis_kiln|homeostatic|incendium|\/quest team/i.test([q.title, ...list(q.description)].join(' ')))
        fail(q.id, 'проверьте текст квеста');
      ref(q.id + '.icon', 'item', q.icon);
      const pos = [q.x, q.y].join(',');
      if (![q.x, q.y].every(Number.isFinite) || positions.has(pos)) fail(q.id, 'ошибка координат');
      positions.add(pos);
      settings(q, { repeatable: false, completion_command: '', dependency_mode: 'all_completed',
        min_required_dependencies: 0, max_completable_dependents: 0, progression_mode: 'linear', invisible: false,
        require_sequential_tasks: 'false', hide_text_until_complete: 'false' });
      if (!Array.isArray(q.dependencies) || typeof (q.optional ?? false) !== 'boolean') fail(q.id, 'формат зависимостей или optional');
      if (new Set(list(q.dependencies)).size !== list(q.dependencies).length) fail(q.id, 'повтор зависимости');
      tasks(q);
      const gate = q.id === gateId(n);
      const shape = gate ? 'diamond' : q.optional ? 'hexagon' : q.id === 'e0/welcome' ? 'star' : 'circle';
      if ((q.shape ?? 'circle') !== shape) fail(q.id, 'неверная форма на карте');
      const xp = rewards(q, n, gate);
      if (gate && (q.optional || xp !== XP_BUDGET[n] / 5)) fail(q.id, 'вратам полагается 20 %');
      if (!q.optional) sum += xp;
      else if (xp !== Math.round(XP_BUDGET[n] / (2 * required))) fail(q.id, 'неверный опыт ветки');
    }
    if (sum !== XP_BUDGET[n]) fail(ch.id, 'бюджет ' + sum + ' вместо ' + XP_BUDGET[n]);
    if (!quests.has(gateId(n))) fail(ch.id, 'отсутствуют врата или финал');
  }

  // Полное замыкание нужно и для необязательных предков через несколько узлов.
  const before = new Map();
  function ancestors(id, active = new Set()) {
    if (active.has(id)) { fail(id, 'цикл зависимостей'); return []; }
    if (before.has(id)) return before.get(id);
    const { q, n } = quests.get(id);
    active.add(id);
    const all = new Set();
    for (const dep of list(q.dependencies)) {
      if (!quests.has(dep)) { fail(id, 'неизвестная зависимость ' + dep); continue; }
      if (quests.get(dep).n !== n && dep !== gateId(n - 1)) fail(id, 'ссылка в другую эпоху ' + dep);
      all.add(dep);
      for (const prev of ancestors(dep, active)) all.add(prev);
    }
    active.delete(id);
    before.set(id, all);
    return all;
  }
  for (const [id, { n, q }] of quests) {
    const deps = ancestors(id);
    if (n && !deps.has(gateId(n - 1))) fail(id, 'нет связи с ' + gateId(n - 1));
    if (!n && id !== 'e0/welcome' && !deps.has('e0/welcome')) fail(id, 'обход приветствия');
    if (q.optional) continue;
    for (const dep of deps) if (quests.get(dep).q.optional) fail(id, 'требует ветку ' + dep);
    const end = gateId(n);
    if (id !== end && quests.has(end) && !ancestors(end).has(id)) fail(end, 'пропущен ' + id);
  }
  return errors;
}

export function checkQuests(root, options) {
  try { return validateBook(loadBook(root), options); }
  catch (error) { return [error.message]; }
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try {
    const [root, ...args] = process.argv.slice(2);
    if (!root || args.length % 2) throw Error('Укажите пакет, при необходимости --removed файл или --registry файл');
    const options = {};
    for (let i = 0; i < args.length; i += 2) {
      if (args[i] === '--removed') options.removed = removedItems(args[i + 1]);
      else if (args[i] === '--registry') options.ids = registry(args[i + 1]);
      else throw Error('Неизвестный параметр ' + args[i]);
    }
    const doc = loadBook(root);
    const errors = validateBook(doc, options);
    if (errors.length) throw Error(errors.join('\n'));
    console.log('OK ' + doc.chapters.flatMap(c => c.quests).length + ' quests');
  } catch (e) {
    console.error(e.message);
    process.exitCode = 1;
  }
}

#!/usr/bin/env node
// Проверяет книгу квестов JustQuests в датапаке сборки (data/*/justquests/quests/**.json).
// Использование: node tools/check-quests.mjs <датапак> [--removed <json Reliable Remover>]
// Печатает «ERROR <квест>: <что не так>», затем «OK <N> quests» или «FAILED <M> errors» (код 1).
//
// Правила глав era_N (эпохи сборки The Long Road):
// - в главах 0–8 ровно одни врата с "team": true и командой function sbs_core:era/open_{N+1};
// - финальная глава 9 допускает совместные задания без перехода в следующую эпоху;
// - каждый квест главы N>0 прямо или через цепочку requires требует врата главы N−1;
// - сумма опыта наград (очки) — в пределах ±10 % от бюджета эпохи (XP_BUDGET; глава без бюджета не проверяется).
// Для всех квестов: есть цели с count > 0; requires ссылаются на существующие квесты; награды не дают
// железо, золото, алмазы и незерит (чугун можно); нет предметов, убранных Reliable Remover, и предметов,
// которые в выживании не получить (UNOBTAINABLE); в текстах нет хардлоков и модов, которых в сборке нет.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

export const XP_BUDGET = { 0: 25, 1: 30, 2: 80, 3: 110, 4: 140, 5: 165, 6: 650 };
const FORBIDDEN_REWARD = /(iron|gold|diamond|netherite)/;
const FORBIDDEN_TEXT = /(хардлок|chapters|выбрасыва|simplekiln|emis_kiln|homeostatic|incendium)/i;
// Предметы, которые есть в реестре, но в выживании не получить: квест с ними не закрыть, награда — дубль-призрак.
// smithing_progression:fiber_string — в SP 26.3 рецепт из 3 волокон даёт minecraft:string с моделью нити из волокна.
export const UNOBTAINABLE = new Set(['smithing_progression:fiber_string']);

function* questFiles(dir) {
  if (!fs.existsSync(dir)) return;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) yield* questFiles(p);
    else if (e.name.endsWith('.json')) yield p;
  }
}

function loadQuests(datapack) {
  const quests = new Map();
  const data = path.join(datapack, 'data');
  for (const ns of fs.existsSync(data) ? fs.readdirSync(data) : []) {
    const root = path.join(data, ns, 'justquests', 'quests');
    for (const file of questFiles(root)) {
      const rel = path.relative(root, file).split(path.sep).join('/').replace(/\.json$/, '');
      const quest = JSON.parse(fs.readFileSync(file, 'utf8'));
      const directory = rel.includes('/') ? rel.split('/')[0] : 'datapack';
      // В JustQuests 0.6.6 служебная категория team сохраняет главу из пути файла.
      const chapter = quest.category === 'team' ? directory : quest.category ?? directory;
      quests.set(`${ns}:${rel}`, { quest, chapter });
    }
  }
  return quests;
}

const texts = (v) => (typeof v === 'string' ? [v] : v && typeof v === 'object' ? Object.values(v) : []);
const itemId = (v) => (typeof v === 'string' ? v : v && typeof v === 'object' ? v.id : undefined);

function rewardItems(rewards) {
  const out = [];
  for (const r of rewards ?? []) {
    if (r.type === 'justquests:give_item') out.push(itemId(r.item));
    if (r.type === 'justquests:choice') out.push(...rewardItems(r.options));
  }
  return out.filter(Boolean);
}

/** Ошибки книги в датапаке; пустой массив — книга в порядке. */
export function checkQuests(datapack, { removed = [] } = {}) {
  const errors = [];
  const quests = loadQuests(datapack);
  const removedSet = new Set(removed);
  const err = (id, text) => errors.push(`${id}: ${text}`);

  for (const [id, { quest }] of quests) {
    const objectives = quest.objectives ?? [];
    if (!objectives.length) err(id, 'no objectives');
    for (const o of objectives) {
      if ('count' in o && !(o.count > 0)) err(id, `objective ${o.type} has count ${o.count}`);
      for (const key of ['item', 'block', 'entity']) {
        const v = itemId(o[key]);
        if (v && removedSet.has(v)) err(id, `removed item ${v} in objective`);
        if (v && UNOBTAINABLE.has(v)) err(id, `unobtainable item ${v} in objective`);
      }
    }
    for (const r of quest.requires ?? []) if (!quests.has(r)) err(id, `requires unknown quest ${r}`);
    for (const item of rewardItems(quest.rewards)) {
      if (FORBIDDEN_REWARD.test(item) && !item.includes('cast_iron')) err(id, `forbidden reward ${item}`);
      if (removedSet.has(item)) err(id, `removed item ${item} in reward`);
      if (UNOBTAINABLE.has(item)) err(id, `unobtainable item ${item} in reward`);
    }
    for (const t of [...texts(quest.title), ...texts(quest.description)]) {
      const m = FORBIDDEN_TEXT.exec(t);
      if (m) err(id, `forbidden text «${m[0]}»`);
    }
  }

  // Главы эпох: врата, связь с вратами прошлой эпохи, бюджет опыта.
  const chapters = new Map();
  for (const [id, { quest, chapter }] of quests) {
    const m = /^era_(\d+)$/.exec(chapter);
    if (!m) continue;
    const n = Number(m[1]);
    if (!chapters.has(n)) chapters.set(n, []);
    chapters.get(n).push([id, quest]);
  }
  const gates = new Map();
  for (const [n, list] of [...chapters].sort((a, b) => a[0] - b[0])) {
    const gateList = list.filter(([, q]) => q.team === true);
    if (n === 9) {
      for (const [id, q] of list) {
        if ((q.rewards ?? []).some((r) => r.type === 'justquests:command' && /^\/?function\s+sbs_core:era\/open_/.test(String(r.command).trim()))) {
          err(id, 'final chapter must not open another era');
        }
      }
    } else if (gateList.length !== 1) { err(`era_${n}`, `era_${n}: ${gateList.length} gates, need 1`); }
    else {
      const [gid, gate] = gateList[0];
      gates.set(n, gid);
      const want = `function sbs_core:era/open_${n + 1}`;
      const ok = (gate.rewards ?? []).some((r) => r.type === 'justquests:command' && String(r.command).replace(/^\//, '').trim() === want);
      if (!ok) err(gid, `gate reward must run ${want}`);
    }
    const xp = list.flatMap(([, q]) => q.rewards ?? []).filter((r) => r.type === 'justquests:xp').reduce((s, r) => s + r.amount, 0);
    const budget = XP_BUDGET[n];
    if (budget !== undefined && Math.abs(xp - budget) > budget * 0.1) err(`era_${n}`, `era_${n}: xp ${xp}, budget ${budget} ±10 %`);
  }
  for (const [n, list] of chapters) {
    if (n === 0) continue;
    const prevGate = gates.get(n - 1);
    if (!prevGate) { err(`era_${n}`, `era_${n}: no gate of era_${n - 1} to require`); continue; }
    for (const [id] of list) {
      const seen = new Set();
      const stack = [id];
      let found = false;
      while (stack.length && !found) {
        const cur = stack.pop();
        if (seen.has(cur)) continue;
        seen.add(cur);
        for (const r of quests.get(cur)?.quest.requires ?? []) {
          if (r === prevGate) { found = true; break; }
          stack.push(r);
        }
      }
      if (!found) err(id, `does not require ${prevGate}`);
    }
  }
  return errors;
}

function readRemoved(file) {
  const rules = JSON.parse(fs.readFileSync(file, 'utf8'));
  return rules.filter((r) => r.action === 'remove').flatMap((r) => r.items ?? []);
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const args = process.argv.slice(2);
  const i = args.indexOf('--removed');
  const removed = i >= 0 ? readRemoved(args.splice(i, 2)[1]) : [];
  const [datapack] = args;
  if (!datapack) {
    console.error('usage: node tools/check-quests.mjs <datapack> [--removed <reliable remover json>]');
    process.exit(2);
  }
  const errors = checkQuests(datapack, { removed });
  for (const e of errors) console.log(`ERROR ${e}`);
  const n = loadQuests(datapack).size;
  console.log(errors.length ? `FAILED ${errors.length} errors` : `OK ${n} quests`);
  process.exit(errors.length ? 1 : 0);
}

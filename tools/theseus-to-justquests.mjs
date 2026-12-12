#!/usr/bin/env node
// Переносит квесты Theseus (сборка друга) в формат JustQuests 0.6.6.
// Использование: node tools/theseus-to-justquests.mjs <папка Theseus> <папка вывода>
// Для каждого *.json (рекурсивно) пишет <вывод>/<имя файла> и печатает «WARN <файл>: <текст>» обо всём, что не
// перенеслось само. Факты в текстах скрипт не правит: результат правится руками под нашу сборку.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

function convertTask(task, warnings) {
  switch (task.type) {
    case 'theseus:item': {
      const type = !task.collection || task.collection === 'automatic' ? 'justquests:have_item' : 'justquests:submit_item';
      return { type, item: task.item, count: task.amount ?? 1 };
    }
    case 'theseus:changed_dimension':
      return { type: 'justquests:visit_dimension', dimension: task.to };
    case 'theseus:check':
      warnings.push('check task needs a manual objective');
      return null;
    default:
      warnings.push(`unknown task type ${task.type}`);
      return null;
  }
}

function convertReward(reward, warnings) {
  switch (reward.type) {
    case 'theseus:xp':
      if (reward.xptype && reward.xptype !== 'points') {
        warnings.push(`xp reward in ${reward.xptype}, not points: ${reward.amount}`);
        return null;
      }
      return { type: 'justquests:xp', amount: reward.amount };
    case 'theseus:command':
      warnings.push(`command reward dropped: ${reward.command}`);
      return null;
    default:
      warnings.push(`unknown reward type ${reward.type}`);
      return null;
  }
}

/** Один квест Theseus → { quest: квест JustQuests, warnings: что перенести руками }. */
export function convertQuest(src) {
  const warnings = [];
  const d = src.display ?? {};
  const lines = [d.subtitle, ...(d.description ?? [])].filter((l) => typeof l === 'string' && l.length > 0);
  const quest = { title: d.title };
  if (lines.length) quest.description = lines.join('\n');
  if (d.icon?.item) quest.icon = d.icon.item;
  if (src.dependencies?.length) quest.requires = [...src.dependencies];
  quest.objectives = Object.values(src.tasks ?? {}).map((t) => convertTask(t, warnings)).filter(Boolean);
  quest.rewards = Object.values(src.rewards ?? {}).map((r) => convertReward(r, warnings)).filter(Boolean);
  return { quest, warnings };
}

function* jsonFiles(dir) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) yield* jsonFiles(p);
    else if (e.name.endsWith('.json')) yield p;
  }
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const [inDir, outDir] = process.argv.slice(2);
  if (!inDir || !outDir) {
    console.error('usage: node tools/theseus-to-justquests.mjs <theseus dir> <out dir>');
    process.exit(2);
  }
  fs.mkdirSync(outDir, { recursive: true });
  let n = 0;
  for (const file of jsonFiles(inDir)) {
    const { quest, warnings } = convertQuest(JSON.parse(fs.readFileSync(file, 'utf8')));
    fs.writeFileSync(path.join(outDir, path.basename(file)), JSON.stringify(quest, null, 2) + '\n');
    for (const w of warnings) console.log(`WARN ${path.basename(file)}: ${w}`);
    n++;
  }
  console.log(`converted ${n} quests`);
}

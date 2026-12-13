import { readFileSync } from 'node:fs';

const dir = new URL('../pack/config/corerpg_quests/book/', import.meta.url);
export const book = JSON.parse(readFileSync(new URL('book.json', dir)));
export const chapters = book.chapter_order.map(id => JSON.parse(readFileSync(new URL('chapters/' + id + '.json', dir))));
export const quest = id => chapters[Number(id[1])].quests.find(q => q.id === id);
export const text = id => quest(id).description.join(' ');
export const items = id => quest(id).tasks.filter(t => t.type === 'item').map(t => t.item);
export const marks = id => quest(id).tasks.filter(t => t.type === 'advancement').map(t => t.advancement);

export function before(id, seen = new Set()) {
  for (const dep of quest(id).dependencies) {
    if (seen.has(dep)) continue;
    seen.add(dep);
    before(dep, seen);
  }
  return seen;
}

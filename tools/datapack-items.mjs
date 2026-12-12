const ITEM_KEYS = new Set(['id', 'name', 'item', 'ingredient', 'ingredients']);
const ID_PATTERN = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/;

export function checkItems(rel, json, knownItems) {
	const errors = [];
	if (/^data\/[^/]+\/tags\/(block|item)\//.test(rel) && Array.isArray(json?.values)) {
		for (const entry of json.values) {
			const raw = typeof entry === 'string' ? entry : entry?.id;
			const name = typeof raw === 'string' ? raw.replace(/^#/, '') : '';
			const id = name.includes(':') ? name : `minecraft:${name}`;
			if (!ID_PATTERN.test(id) || (entry?.required !== undefined && typeof entry.required !== 'boolean')) {
				errors.push(`ERROR ${rel}: invalid tag entry ${JSON.stringify(entry)}`);
				continue;
			}
			if (raw.startsWith('#') || knownItems.has(id)) continue;
			// Пропускаем только необязательные ссылки на отсутствующий набор предметов.
			const prefix = id.slice(0, id.indexOf(':') + 1);
			if (entry.required === false && !hasNamespace(knownItems, prefix)) continue;
			errors.push(`ERROR ${rel}: unknown item ${id}`);
		}
		return errors;
	}
	for (const id of referencedItems(json, null, null)) {
		if (!knownItems.has(id)) errors.push(`ERROR ${rel}: unknown item ${id}`);
	}
	return errors;
}

function hasNamespace(knownItems, prefix) {
	for (const item of knownItems) if (item.startsWith(prefix)) return true;
	return false;
}

/** Id предметов под ключами ITEM_KEYS; поддеревья жидкостей и имена тегов пропускаем. */
function referencedItems(node, parent, parentKey) {
	const found = [];
	if (Array.isArray(node)) {
		for (const child of node) found.push(...referencedItems(child, parent, parentKey));
		return found;
	}
	if (typeof node === 'string') {
		const isTagName = parentKey === 'name' && parent && parent.type === 'minecraft:tag';
		if (ITEM_KEYS.has(parentKey) && !isTagName && !node.startsWith('#') && ID_PATTERN.test(node)) found.push(node);
		return found;
	}
	if (node && typeof node === 'object') {
		for (const [key, value] of Object.entries(node)) {
			if (/fluid/.test(key)) continue;
			found.push(...referencedItems(value, node, key));
		}
	}
	return found;
}

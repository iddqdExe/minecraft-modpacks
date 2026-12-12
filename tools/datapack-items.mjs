const ITEM_KEYS = new Set(['id', 'name', 'item', 'ingredient', 'ingredients', 'itemInputs']);
const ID_PATTERN = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/;

// У Mekanism одинаковые поля id и ingredient встречаются в разных реестрах.
const CHEMICAL_OUTPUT = new Set([
	'chemical_conversion', 'oxidizing', 'dissolution', 'washing', 'chemical_infusing',
	'pigment_extracting', 'pigment_mixing', 'centrifuging', 'activating', 'separating',
]);
const CHEMICAL_INPUT = new Set(['centrifuging', 'activating', 'crystallizing']);

function isChemical(type, key) {
	if (key === 'chemical_input' || key === 'chemical_output') return true;
	if (key === 'output') return CHEMICAL_OUTPUT.has(type);
	if (key === 'input') return CHEMICAL_INPUT.has(type);
	if (key === 'chemical') return type === 'reaction';
	return (type === 'chemical_infusing' || type === 'pigment_mixing') && (key === 'left_input' || key === 'right_input');
}

export function checkItems(rel, json, knownItems, knownChemicals = new Set()) {
	const errors = [];
	const tagKind = /^data\/[^/]+\/tags\/(block|item|function)\//.exec(rel)?.[1];
	if (tagKind && Array.isArray(json?.values)) {
		for (const entry of json.values) {
			const raw = typeof entry === 'string' ? entry : entry?.id;
			const name = typeof raw === 'string' ? raw.replace(/^#/, '') : '';
			const id = name.includes(':') ? name : `minecraft:${name}`;
			if (!ID_PATTERN.test(id) || (entry?.required !== undefined && typeof entry.required !== 'boolean')) {
				errors.push(`ERROR ${rel}: invalid tag entry ${JSON.stringify(entry)}`);
				continue;
			}
			if (tagKind === 'function' || raw.startsWith('#') || knownItems.has(id)) continue;
			// Пропускаем только необязательные ссылки на отсутствующий набор предметов.
			const prefix = id.slice(0, id.indexOf(':') + 1);
			if (entry.required === false && !hasNamespace(knownItems, prefix)) continue;
			errors.push(`ERROR ${rel}: unknown item ${id}`);
		}
		return errors;
	}
	const type = rel.includes('/recipe/') && /^mekanism:(.+)$/.exec(json?.type)?.[1];
	for (const [id, chemical] of referencedItems(json, null, null, type)) {
		const registry = chemical ? knownChemicals : knownItems;
		if (!registry.has(id)) errors.push(`ERROR ${rel}: unknown ${chemical ? 'chemical' : 'item'} ${id}`);
	}
	return errors;
}

function hasNamespace(knownItems, prefix) {
	for (const item of knownItems) if (item.startsWith(prefix)) return true;
	return false;
}

/** Id предметов под ключами ITEM_KEYS; поддеревья жидкостей и имена тегов пропускаем. */
function referencedItems(node, parent, parentKey, type, chemical = false) {
	const found = [];
	if (Array.isArray(node)) {
		for (const child of node) found.push(...referencedItems(child, parent, parentKey, type, chemical));
		return found;
	}
	if (typeof node === 'string') {
		const isTagName = parentKey === 'name' && parent && parent.type === 'minecraft:tag';
		if (ITEM_KEYS.has(parentKey) && !isTagName && !node.startsWith('#') && ID_PATTERN.test(node)) found.push([node, chemical]);
		return found;
	}
	if (node && typeof node === 'object') {
		for (const [key, value] of Object.entries(node)) {
			if (/fluid/.test(key)) continue;
			if (type === 'evaporating' && (key === 'input' || key === 'output')) continue;
			if (type === 'separating' && key === 'input') continue;
			const field = parentKey === 'key' ? 'ingredient' : key;
			found.push(...referencedItems(value, node, field, type, chemical || (!!type && isChemical(type, key))));
		}
	}
	return found;
}

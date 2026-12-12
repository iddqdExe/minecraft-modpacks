const ALL_MODS = 'fabric:all_mods_loaded';

export function readManifest(text) {
	// Fabric допускает неэкранированные переводы строк в описании некоторых модов.
	return JSON.parse(text.replace(/"(?:[^"\\]|\\.)*"/g, s => s.replace(/[\r\n\t]/g, ' ')));
}

function missing(condition, mods) {
	if (condition?.condition !== ALL_MODS || !Array.isArray(condition.values)) {
		throw new Error(`Unsupported overlay condition: ${JSON.stringify(condition)}`);
	}
	return condition.values.some(id => !mods.has(id));
}

export function activeOverlays(metadata, mods) {
	const layers = [];
	for (const { directory, condition } of metadata['fabric:overlays']?.entries ?? []) {
		if (typeof directory !== 'string' || !/^[a-zA-Z0-9_-][a-zA-Z0-9_.-]*$/.test(directory)) {
			throw new Error(`Invalid overlay directory: ${directory}`);
		}
		if (!missing(condition, mods)) layers.push(directory);
	}
	return layers;
}

export function missingMods(resource, mods) {
	const conditions = resource?.['fabric:load_conditions'];
	return Array.isArray(conditions) && conditions.some(c => c?.condition === ALL_MODS && missing(c, mods));
}

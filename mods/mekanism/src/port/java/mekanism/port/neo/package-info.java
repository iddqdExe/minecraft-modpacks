/**
 * Совместимость с используемыми в Mekanism частями NeoForge на базе Fabric API.
 * Ядро импортирует этот пакет вместо {@code net.neoforged.neoforge}.
 * <p>
 * Внутри Mekanism жидкость измеряется в mB. Мосты переводят её в капли Fabric Transfer API,
 * энергию передают через Team Reborn Energy.
 * <p>
 * Базовые адаптеры взяты из порта Oritech под CC0, пути и хеши приведены в tools/oritech.tsv.
 * Загрузчик data maps разработан отдельно для Mekanism.
 */
package mekanism.port.neo;

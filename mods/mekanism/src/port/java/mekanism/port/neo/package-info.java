/**
 * Слой совместимости порта: API NeoForge, которым пользуется Mekanism (transfer, жидкости, capabilities),
 * повторён поверх Fabric API. Пакеты и имена классов совпадают с NeoForge, поэтому код оригинала переносится
 * заменой префикса импортов {@code net.neoforged.neoforge.} на {@code mekanism.port.neo.}.
 * <p>
 * Внутри Mekanism количества те же, что в NeoForge: предметы и энергия в штуках, жидкости в mB.
 * На границе с другими модами — адаптеры к Fabric Transfer API (жидкости в каплях) и Team Reborn Energy.
 * Код написан заново по документации и поведению NeoForge, исходники NeoForge не копировались.
 */
package mekanism.port.neo;


package io.github.iddqdexe.modpackscompat.compat;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Выбор шейдерпака проверяем при загрузке. Сборка мода не требует jar Aetherium и Oritech. */
public final class EtherealCompat {
	private static final Logger LOGGER = LoggerFactory.getLogger("modpacks_compat");
	private static final String SHADERS = "dev.spacebod.aetherium.shaders.";
	private static final Identifier OIL = Identifier.parse("oritech:still_oil_block");
	private static volatile Block opaqueOil;

	private EtherealCompat() {}

	public static boolean active() {
		try {
			var settings = Class.forName(SHADERS + "config.ShaderPackSettings");
			return Optional.of("Ethereal1.0.2.zip").equals(settings.getMethod("activePack").invoke(null));
		} catch (ReflectiveOperationException | LinkageError e) {
			LOGGER.warn("Не удалось определить активный шейдер Aetherium", e);
			return false;
		}
	}

	/** Aetherium сбрасывает таблицу при выключении шейдеров, затем собирает её для нового пака. */
	public static void updateOil(boolean hasLayers) {
		opaqueOil = hasLayers && active() ? BuiltInRegistries.BLOCK.getOptional(OIL).orElse(null) : null;
		if (opaqueOil != null) LOGGER.info("Ethereal: нефть Oritech в непрозрачном проходе");
	}

	public static boolean isOpaqueOil(Block block) {
		return block == opaqueOil;
	}
}

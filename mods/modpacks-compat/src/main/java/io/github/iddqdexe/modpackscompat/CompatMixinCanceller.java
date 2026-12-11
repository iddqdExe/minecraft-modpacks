package io.github.iddqdexe.modpackscompat;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Отменяет чужие миксины, которые ломают игру в наших сборках.
 */
public final class CompatMixinCanceller implements MixinCanceller {
	private static final Logger LOGGER = LoggerFactory.getLogger("modpacks_compat");

	/**
	 * Smithing Progression ищет поле lanternItems в HeldItemHandler, а в NEA 1.12 оно переехало
	 * в LanternAnimation: без отмены игра падает при запуске. Замена —
	 * {@link io.github.iddqdexe.modpackscompat.mixin.smithingprogression.NeaLanternAnimationMixin}.
	 */
	private static final Set<String> CANCELLED = Set.of(
		"com.adio501.orelanterns.mixin.NeaLanternMixin"
	);

	@Override
	public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
		if (CANCELLED.contains(mixinClassName)) {
			LOGGER.info("Отменён миксин {} (цели: {})", mixinClassName, targetClassNames);
			return true;
		}
		return false;
	}
}

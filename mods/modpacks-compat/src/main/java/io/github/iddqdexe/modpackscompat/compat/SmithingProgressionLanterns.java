package io.github.iddqdexe.modpackscompat.compat;

import java.util.Collection;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Доступ к фонарям Smithing Progression. Его классы берём рефлексией: код мода не копируем
 * и при сборке от него не зависим.
 */
public final class SmithingProgressionLanterns {
	private static final Logger LOGGER = LoggerFactory.getLogger("modpacks_compat");
	private static final String LANTERNS_CLASS = "com.adio501.orelanterns.Lanterns";

	private SmithingProgressionLanterns() {
	}

	public static void addTo(Set<Object> target) {
		if (target == null) {
			LOGGER.warn("Список фонарей NEA ещё не создан, фонари Smithing Progression не добавлены");
			return;
		}
		try {
			Object items = Class.forName(LANTERNS_CLASS).getField("ITEMS").get(null);
			if (items instanceof Collection<?> collection) {
				target.addAll(collection);
				LOGGER.info("Фонари Smithing Progression добавлены в анимацию NEA: {}", collection.size());
			} else {
				LOGGER.warn("{}.ITEMS — не коллекция: {}", LANTERNS_CLASS, items);
			}
		} catch (ReflectiveOperationException | LinkageError e) {
			LOGGER.warn("Не удалось взять фонари Smithing Progression", e);
		}
	}
}

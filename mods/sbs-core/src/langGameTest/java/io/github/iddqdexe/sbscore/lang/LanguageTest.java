package io.github.iddqdexe.sbscore.lang;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.language.I18n;
import org.slf4j.LoggerFactory;

@SuppressWarnings("UnstableApiUsage")
public class LanguageTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> {
			var languages = client.getLanguageManager();
			languages.setSelected("ru_ru");
			languages.onResourceManagerReload(client.getResourceManager());

			// В самой Stellarity здесь английская копия. Два других имени берём из jar модов.
			check("block.stellarity.phantom_item_frame", "Призрачная рамка");
			check("block.stellarity.pixie_in_a_jar", "Пикси в банке");
			check("item.oritech.nickel_ingot", "Слиток никеля");
			if (FabricLoader.getInstance().getModContainer("sbs_core").orElseThrow()
					.findPath("assets/oritech/lang/ru_ru.json").isPresent()) {
				String mode = I18n.get("tooltip.oritech.enderic_railgun.status.begin");
				if (!mode.matches(".*[А-Яа-яЁё].*")) throw new AssertionError(mode);
			}
		});
	}

	private static void check(String key, String expected) {
		String actual = I18n.get(key);
		LoggerFactory.getLogger(LanguageTest.class).info("{} → {}", key, actual);
		if (!expected.equals(actual)) throw new AssertionError(key + " ≠ " + expected + " (" + actual + ")");
	}
}

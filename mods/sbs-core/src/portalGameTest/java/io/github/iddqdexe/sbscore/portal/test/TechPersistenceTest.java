package io.github.iddqdexe.sbscore.portal.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;

// Два запуска GameTestServer с одним каталогом мира. На втором сервере запрещено готовить табло заново.
public class TechPersistenceTest {
	@GameTest
	public void sharedWorld(GameTestHelper h) {
		var f = new PortalFixture(h);
		f.frame();
		var scores = new TechScores(f.player);
		var core = PortalFixture.stack("mekanism:teleportation_core", 1);
		if ("save".equals(System.getProperty("sbs.portalTests"))) {
			var partner = h.makeMockServerPlayerInLevel();
			partner.setGameMode(GameType.SURVIVAL);
			h.assertTrue(!partner.getUUID().equals(f.player.getUUID()), "Совпали игроки");
			var other = new TechScores(partner);
			scores.prepare(null, null);
			other.set("#reactor", 1);
			f.use(core);
			h.assertTrue(!f.open() && core.getCount() == 1, "Одного реактора недостаточно");
			scores.set("#five", 1);
			h.assertTrue(other.read("#five") == 1 && other.read("#reactor") == 1, "Игроки не разделяют прогресс");
		}
		h.assertTrue(scores.objective() != null && Integer.valueOf(1).equals(scores.read("#five"))
				&& Integer.valueOf(1).equals(scores.read("#reactor")), "Мир не сохранил оба условия");
		f.use(core);
		h.assertTrue(f.open() && core.isEmpty(), "После выполнения условий не открылся портал");
		h.assertTrue(scores.read("#five") == 1 && scores.read("#reactor") == 1, "Флаги расходуются при открытии");
		h.succeed();
	}
}

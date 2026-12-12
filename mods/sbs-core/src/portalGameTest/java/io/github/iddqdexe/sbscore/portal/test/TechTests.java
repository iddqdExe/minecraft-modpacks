package io.github.iddqdexe.sbscore.portal.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.GameType;

import java.util.Objects;

public class TechTests {
	@GameTest
	public void noObjective(GameTestHelper h) {
		var f = new PortalFixture(h);
		var scores = new TechScores(f.player);
		scores.clear();
		f.frame();
		f.player.setGameMode(GameType.CREATIVE);
		denied(h, f, "both");
		f.player.setGameMode(GameType.SURVIVAL);
		denied(h, f, "both");
		h.assertTrue(scores.objective() == null, "Портал создал отсутствующую цель");
		h.succeed();
	}

	@GameTest
	public void missingScores(GameTestHelper h) {
		check(h, null, null, "both");
		check(h, 1, null, "reactor");
		check(h, null, 1, "five");
		h.succeed();
	}

	@GameTest
	public void neither(GameTestHelper h) {
		check(h, 0, 0, "both");
		h.succeed();
	}

	@GameTest
	public void onlyFive(GameTestHelper h) {
		check(h, 1, 0, "reactor");
		h.succeed();
	}

	@GameTest
	public void onlyReactor(GameTestHelper h) {
		check(h, 0, 1, "five");
		h.succeed();
	}

	@GameTest
	public void both(GameTestHelper h) {
		check(h, 1, 1, null);
		h.succeed();
	}

	@GameTest
	public void sharedProgress(GameTestHelper h) {
		var f = new PortalFixture(h);
		var partner = h.makeMockServerPlayerInLevel();
		var scores = new TechScores(f.player);
		scores.prepare(null, null);
		f.frame();
		scores.set("#five", 1);
		denied(h, f, "reactor");
		new TechScores(partner).set("#reactor", 1);
		var cores = PortalFixture.stack("mekanism:teleportation_core", 2);
		f.use(cores);
		h.assertTrue(f.open() && cores.getCount() == 1, "Не зачтены общие результаты");
		scores.clear();
		PortalFixture.lastMessage = null;
		f.use(cores);
		h.assertTrue(f.open() && cores.getCount() == 1 && PortalFixture.lastMessage == null,
				"Повторная проверка условий у действующего портала");
		f.frame();
		denied(h, f, "both");
		h.succeed();
	}

	private static void check(GameTestHelper h, Integer five, Integer reactor, String missing) {
		var f = new PortalFixture(h);
		var scores = new TechScores(f.player);
		scores.prepare(five, reactor);
		var original = scores.objective();
		for (var mode : new GameType[] { GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR }) {
			f.player.setGameMode(mode);
			f.frame();
			if (mode == GameType.ADVENTURE || mode == GameType.SPECTATOR) {
				var core = PortalFixture.stack("mekanism:teleportation_core", 1);
				f.use(core);
				h.assertTrue(!f.open() && core.getCount() == 1, "Обход запрета строительства в режиме " + mode);
			} else if (missing != null) {
				denied(h, f, missing);
			} else {
				var cores = PortalFixture.stack("mekanism:teleportation_core", 2);
				f.use(cores);
				h.assertTrue(f.open() && cores.getCount() == (mode == GameType.CREATIVE ? 2 : 1), "Цена в режиме " + mode);
			}
			h.assertTrue(scores.objective() == original && Objects.equals(scores.read("#five"), five)
					&& Objects.equals(scores.read("#reactor"), reactor), "Портал изменил табло");
		}
	}

	private static void denied(GameTestHelper h, PortalFixture f, String missing) {
		PortalFixture.lastMessage = null;
		var cores = PortalFixture.stack("mekanism:teleportation_core", 2);
		f.use(cores);
		h.assertTrue(!f.open() && cores.getCount() == 2, "Открытие без условий или расход ядра: " + missing);
		for (int x = 0; x < 2; x++) {
			for (int y = 1; y <= 3; y++) {
				h.assertTrue(f.level.isEmptyBlock(f.base.east(x).above(y)), "Изменён проём при отказе");
			}
		}
		h.assertTrue(PortalFixture.lastMessage != null && PortalFixture.lastMessage.getContents() instanceof TranslatableContents text
				&& text.getKey().equals("message.sbs_core.aether_requires_" + missing), "Нет точной подсказки: " + missing);
	}
}

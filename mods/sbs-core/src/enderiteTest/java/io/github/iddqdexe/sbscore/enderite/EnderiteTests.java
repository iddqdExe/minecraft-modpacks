package io.github.iddqdexe.sbscore.enderite;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.scores.ScoreHolder;

import java.util.List;
import java.util.UUID;

public class EnderiteTests {
	private static final ResourceKey<Recipe<?>> SCRAP = ResourceKey.create(Registries.RECIPE,
			Identifier.parse("enderitemod:enderite_scrap"));

	private static Integer score(GameTestHelper h, String name, String objective) {
		var board = h.getLevel().getScoreboard();
		var key = board.getObjective(objective);
		h.assertTrue(key != null, "Не создалось табло " + objective);
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), key);
		return score == null ? null : score.value();
	}

	private static void recipe(GameTestHelper h, boolean open) {
		var level = h.getLevel();
		var manager = level.recipeAccess();
		var input = new SingleRecipeInput(new ItemStack(Machines.ORE));
		var holder = manager.byKey(SCRAP).orElseThrow();
		h.assertTrue(holder.value() instanceof BlastingRecipe r && r.cookingTime() == 400
				&& r.assemble(input).is(Machines.SCRAP), "Оригинал Enderite должен остаться в данных");
		h.assertValueEqual(manager.getRecipeFor(RecipeType.BLASTING, input, level).isPresent(), open, "Подбор рецепта на сервере");
		Machines.adapters(h);
	}

	private static void reload(GameTestHelper h, Runnable next) {
		var server = h.getLevel().getServer();
		server.reloadResources(server.getPackRepository().getSelectedIds()).join();
		h.runAfterDelay(2, next);
	}

	@GameTest(maxTicks = 600)
	public void processing(GameTestHelper h) {
		var mode = System.getProperty("sbs.enderite.mode");
		var server = h.getLevel().getServer();
		boolean partial = mode.equals("partial");
		for (var id : List.of("enderitemod", "create", "oritech", "mekanism", "endrem", "aether_ii", "mr_true_ending")) {
			boolean loaded = FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getId().equals(id)).orElse(false);
			h.assertValueEqual(loaded, !partial || !(id.equals("aether_ii") || id.equals("endrem")), id);
		}
		h.assertValueEqual(score(h, "#enabled", "tlr_eyes"), partial ? 0 : 1, "Интеграция сборки");
		h.assertTrue(server.getPlayerList().getPlayerCount() == 0, "Проверка без игроков");
		var dragon = score(h, "#dragon", "sbs_core.era");
		h.assertTrue(mode.equals("load") ? Integer.valueOf(1).equals(dragon) : dragon == null, "Начальный флаг " + dragon);
		System.out.printf("Эндерит, режим %s, #dragon=%s%n", mode, dragon);
		new Machines(h, Items.RAW_IRON).run(true, Items.IRON_INGOT);
		if (mode.equals("save")) {
			var line = new Machines(h, Machines.ORE);
			line.run(false, Machines.SCRAP);
			recipe(h, false);
			reload(h, () -> fight(h, line));
		} else {
			checkOpen(h);
			reload(h, () -> {
				checkOpen(h);
				if (mode.equals("load")) Machines.hotFurnace(h);
				h.succeed();
			});
		}
	}

	private static final class Visitor extends ServerPlayer {
		int hints;

		Visitor(ServerLevel level, CommonListenerCookie login) {
			super(level.getServer(), level, login.gameProfile(), login.clientInformation());
		}

		@Override
		public void sendSystemMessage(Component text) {
			if (text.getContents() instanceof TranslatableContents hint && hint.getKey().equals("hint.sbs_core.enderite")) hints++;
			super.sendSystemMessage(text);
		}
	}

	private static Visitor join(GameTestHelper h, String name) {
		var server = h.getLevel().getServer();
		var profile = new GameProfile(UUID.randomUUID(), name);
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new Visitor(h.getLevel(), cookie);
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	private static void fight(GameTestHelper h, Machines line) {
		var level = h.getLevel();
		var server = level.getServer();
		line.run(false, Machines.SCRAP);
		recipe(h, false);
		var winner = join(h, "Winner");
		line.inspect(winner);
		h.assertValueEqual(winner.hints, 1, "Одна подсказка о причине остановки");
		var dragon = h.spawn(EntityTypes.ENDER_DRAGON, 2, 2, 2);
		dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
		dragon.hurt(level, dragon.head, winner.damageSources().playerAttack(winner), 1000);
		h.assertValueEqual(score(h, "#dragon", "sbs_core.era"), 1, "Победа должна открывать обработку сразу");
		server.getPlayerList().remove(winner);
		h.assertValueEqual(server.getPlayerList().getPlayerCount(), 0, "Победитель вышел");
		line.run(true, Machines.SCRAP);
		recipe(h, true);
		var late = join(h, "Late");
		var kill = server.getAdvancements().get(Identifier.parse("minecraft:end/kill_dragon"));
		h.assertFalse(late.getAdvancements().getOrStartProgress(kill).isDone(), "Второй игрок в бою не участвовал");
		var next = new Machines(h, Machines.ORE);
		next.inspect(late);
		h.assertValueEqual(late.hints, 0, "После победы не должно быть подсказки о запрете");
		next.run(true, Machines.SCRAP);
		server.getPlayerList().remove(late);
		h.spawn(EntityTypes.ENDER_DRAGON, 3, 3, 3);
		reload(h, () -> {
			checkOpen(h);
			h.succeed();
		});
	}

	private static void checkOpen(GameTestHelper h) {
		recipe(h, true);
		new Machines(h, Machines.ORE).run(true, Machines.SCRAP);
	}
}

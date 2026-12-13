package io.github.iddqdexe.sbscore;

import com.adio501.unbreakablesmithing.Crawling;
import com.adio501.unbreakablesmithing.PlayerBodies;
import com.mojang.authlib.GameProfile;
import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.scores.ScoreHolder;

/** Оба игрока в одном мире. Пул общий, поэтому шаги выполняются последовательно. */
public class SharedLivesGameTest {
	private GameTestHelper test;
	private ServerPlayer patient;
	private ServerPlayer partner;

	@GameTest(maxTicks = 7000)
	public void sharedLives(GameTestHelper helper) {
		test = helper;
		// Loom сохраняет мир GameTest между прогонами.
		var functions = test.getLevel().getServer().getFunctions();
		functions.execute(functions.get(Identifier.parse("sbs_lives:init")).orElseThrow(), functions.getGameLoopSender());
		patient = join(new GameProfile(UUID.randomUUID(), "Patient"));
		partner = join(new GameProfile(UUID.randomUUID(), "Partner"));
		partner.snapTo(patient.getX() + 1, patient.getY(), patient.getZ());
		pool(5, "Начало");
		patient.experienceLevel = 17;
		patient.experienceProgress = 0.375F;
		patient.totalExperience = 409;
		boolean smithing = FabricLoader.getInstance().isModLoaded("smithing_progression");
		test.assertValueEqual(smithing, Boolean.getBoolean("sbs.test.smithing"), "Состав стенда");
		if (!smithing) {
			patient.kill(test.getLevel());
			test.assertTrue(test.getLevel().getEntitiesOfClass(ExperienceOrb.class,
					patient.getBoundingBox().inflate(3)).isEmpty(), "После смерти выпал опыт");
			test.startSequence().thenExecuteAfter(2, () -> {
				pool(4, "Обычная смерть");
				vanillaRespawn();
			}).thenExecuteAfter(2, () -> {
				pool(4, "Обычное возрождение");
				keptExperience();
			}).thenSucceed();
			return;
		}

		var sequence = test.startSequence();
		rescueAndTimeout(sequence);
		rejoinDuringKnockout(sequence);
		sameTickDeathAndLateRescue(sequence);
		lastLives(sequence);
		sequence.thenSucceed();
	}

	private void rescueAndTimeout(GameTestSequence sequence) {
		sequence.thenExecute(this::knockOut).thenExecuteAfter(10, () -> {
			pool(5, "Ожидание спасения");
			rescue(patient);
			test.assertFalse(Crawling.active(patient), "Шприц поднял игрока");
		}).thenExecuteAfter(2, () -> {
			pool(5, "Спасение напарником");
			knockOut();
		}).thenExecuteAfter(1198, () -> {
			test.assertTrue(Crawling.active(patient), "Игрок всё ещё в нокауте");
			pool(5, "До конца нокаута");
		}).thenExecuteAfter(5, () -> {
			test.assertFalse(Crawling.active(patient), "Таймер Smithing истёк");
			pool(4, "Таймаут без спасения");
			rejoin();
		}).thenExecuteAfter(3, () -> {
			pool(4, "Перезаход после таймаута");
			test.assertTrue(patient.isSpectator(), "Тело ожидает выбора");
			patient.kill(test.getLevel());
			test.assertFalse(patient.isAlive(), "Повторная смерть дошла до ванили");
		}).thenExecuteAfter(2, () -> {
			pool(4, "Смерть при уже учтённом нокауте");
			vanillaRespawn();
			PlayerBodies.requestRespawn(patient);
		}).thenExecuteAfter(3, () -> {
			test.assertFalse(patient.isSpectator(), "Smithing возродил игрока");
			pool(4, "Возрождение ванили и Smithing");
			keptExperience();
			// В творческом режиме Smithing пропускает обычную смерть.
			patient.setGameMode(GameType.CREATIVE);
			patient.kill(test.getLevel());
			test.assertFalse(patient.isAlive(), "Отдельная смерть дошла до ванили");
		}).thenExecuteAfter(2, () -> {
			pool(3, "Следующая самостоятельная смерть");
			vanillaRespawn();
			patient.setGameMode(GameType.SURVIVAL);
		});
	}

	private void rejoinDuringKnockout(GameTestSequence sequence) {
		sequence.thenExecuteAfter(2, () -> {
			patient.snapTo(partner.getX() + 1, partner.getY(), partner.getZ());
			knockOut();
			test.getLevel().getServer().getPlayerList().remove(patient);
			rescue(test.findOneEntity(EntityTypes.MANNEQUIN));
			patient = join(patient.getGameProfile());
		}).thenExecuteAfter(3, () -> {
			test.assertFalse(patient.isSpectator(), "Напарник спас тело до входа");
			pool(3, "Спасение после выхода во время нокаута");
			knockOut();
			rejoin();
		}).thenExecuteAfter(3, () -> {
			test.assertTrue(patient.isSpectator(), "Тело ещё можно спасти");
			pool(3, "Перезаход без решения");
			PlayerBodies.requestRespawn(patient);
		}).thenExecuteAfter(3, () -> {
			test.assertFalse(patient.isSpectator(), "Игрок выбрал возрождение");
			pool(2, "Отказ от спасения после перезахода");
			keptExperience();
		});
	}

	private void sameTickDeathAndLateRescue(GameTestSequence sequence) {
		sequence.thenExecute(() -> {
			patient.snapTo(partner.getX() + 1, partner.getY(), partner.getZ());
			knockOut();
		}).thenExecuteAfter(1198, () -> {
			// Доводим Smithing до конца отсчёта и убиваем наблюдателя до следующего тика датапака.
			test.assertTrue(Crawling.active(patient), "Отсчёт ещё идёт");
			for (int i = 0; i < 5 && Crawling.active(patient); i++) Crawling.tick(patient);
			test.assertTrue(patient.isSpectator(), "Таймаут с созданием тела");
			patient.kill(test.getLevel());
			test.assertFalse(patient.isAlive(), "Смерть в том же тике");
		}).thenExecuteAfter(2, () -> {
			pool(1, "Таймаут и смерть в одном тике");
			vanillaRespawn();
			rescue(test.findOneEntity(EntityTypes.MANNEQUIN));
		}).thenExecuteAfter(3, () -> {
			test.assertFalse(patient.isSpectator(), "Напарник вернул игрока после таймаута");
			pool(1, "Позднее спасение не возвращает жизнь");
			// Ещё одна жизнь для проверки двух последних исходов.
			var functions = test.getLevel().getServer().getFunctions();
			functions.execute(functions.get(Identifier.parse("sbs_lives:add")).orElseThrow(), functions.getGameLoopSender());
			pool(2, "Подготовка к проверке последних жизней");
		});
	}

	private void lastLives(GameTestSequence sequence) {
		sequence.thenExecute(this::knockOut).thenExecuteAfter(1198, () -> {
			// Smithing откажется создавать тело, но нокаут всё равно окончится без спасения.
			patient.setGameMode(GameType.CREATIVE);
		}).thenExecuteAfter(5, () -> {
			test.assertFalse(Crawling.active(patient) || patient.isSpectator(), "Игрок встал сам");
			pool(1, "Таймаут без тела");
			patient.setGameMode(GameType.SURVIVAL);
			knockOut();
		}).thenExecuteAfter(1203, () -> {
			pool(0, "Последняя жизнь");
			test.assertTrue(patient.entityTags().contains("sbs_lives.out"), "Выбыл пострадавший");
			test.assertFalse(partner.isSpectator(), "Напарник продолжает игру");
			PlayerBodies.requestRespawn(patient);
		}).thenExecuteAfter(3, () -> {
			test.assertTrue(patient.isSpectator(), "Возрождение не отменило выбывание");
			rejoin();
		}).thenExecuteAfter(3, () -> {
			test.assertTrue(patient.isSpectator(), "Перезаход не отменил выбывание");
			partner.kill(test.getLevel());
		}).thenExecuteAfter(1203, () -> {
			pool(0, "Второй игрок выбыл при пустом пуле");
			test.assertTrue(partner.isSpectator() && partner.entityTags().contains("sbs_lives.out"), "Выбыли оба");
			var board = test.getLevel().getScoreboard();
			test.assertValueEqual(board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#over"),
					board.getObjective("sbs_lives")).value(), 1, "Игра окончена");
		});
	}

	private void rejoin() {
		test.getLevel().getServer().getPlayerList().remove(patient);
		patient = join(patient.getGameProfile());
	}

	private void knockOut() {
		patient.kill(test.getLevel());
		test.assertTrue(Crawling.active(patient), "Смертельный урон перехвачен Smithing");
	}

	private void rescue(LivingEntity target) {
		var id = Identifier.parse("smithing_progression:lifeblood_syringe");
		var syringe = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
		partner.setItemInHand(InteractionHand.MAIN_HAND, syringe);
		syringe.interactLivingEntity(partner, target, InteractionHand.MAIN_HAND);
		test.assertTrue(partner.isUsingItem(), "Напарник начал спасение");
		partner.setItemInHand(InteractionHand.MAIN_HAND, syringe.finishUsingItem(test.getLevel(), partner));
		partner.stopUsingItem();
	}

	private ServerPlayer join(GameProfile profile) {
		var level = test.getLevel();
		var server = level.getServer();
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new ServerPlayer(server, level, profile, cookie.clientInformation());
		var players = server.getPlayerList();
		var saved = players.loadPlayerData(player.nameAndId());
		if (saved.isPresent()) {
			player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved.get()));
		} else {
			var pos = test.absolutePos(new BlockPos(1, 2, 1));
			player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		}
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		players.placeNewPlayer(connection, player, cookie);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		if (saved.isEmpty()) player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	private void keptExperience() {
		test.assertValueEqual(patient.experienceLevel, 17, "Уровень после смерти");
		test.assertValueEqual(patient.experienceProgress, 0.375F, "Прогресс уровня");
		test.assertValueEqual(patient.totalExperience, 409, "Очки опыта");
		test.assertValueEqual(((LevelHunger.Holder) patient.getFoodData()).sbsCore$getMaxFood(), 12, "Предел голода");
	}

	private void vanillaRespawn() {
		var connection = patient.connection;
		connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
		connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		patient = connection.getPlayer();
		test.assertTrue(patient.isAlive() && connection.hasClientLoaded(), "Завершено ванильное возрождение");
	}

	private void pool(int expected, String step) {
		var board = test.getLevel().getScoreboard();
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#pool"), board.getObjective("sbs_lives"));
		test.assertTrue(score != null, "Датапак shared-lives загружен");
		test.assertValueEqual(score.value(), expected, step);
		SbsCore.LOGGER.info("{} — осталось жизней {}", step, score.value());
	}
}

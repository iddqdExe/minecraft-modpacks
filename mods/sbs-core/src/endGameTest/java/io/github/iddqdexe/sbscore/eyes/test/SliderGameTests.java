package io.github.iddqdexe.sbscore.eyes.test;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.ScoreboardSaveData;

import java.io.IOException;
import java.util.Set;

import static io.github.iddqdexe.sbscore.eyes.test.EyesGameTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

public class SliderGameTests {
	private static ServerLevel isles(GameTestHelper h) {
		var level = h.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
				Identifier.parse("aether_ii:aether_holy_isles")));
		h.assertTrue(level != null, "Нет измерения Holy Isles");
		return level;
	}

	// Шаблон и список процессоров из оригинальных данных. Самого босса,
	// его Dungeon и выпадение награды тест не создаёт.
	private static LivingEntity room(GameTestHelper h, ServerLevel level, int x) {
		var pos = level == h.getLevel() ? h.absolutePos(new BlockPos(0, 100, 0)) : new BlockPos(x, 120, 0);
		var template = level.getStructureTemplateManager().get(Identifier.parse("aether_ii:sentry_ruins/boss_room")).orElseThrow();
		var settings = new StructurePlaceSettings().setFinalizeEntities(true);
		level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
				.getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, Identifier.parse("aether_ii:sentry_ruins_boss_room")))
				.value().list().forEach(settings::addProcessor);
		h.assertTrue(template.placeInWorld(level, pos, pos, settings, level.getRandom(), 2), "Нет комнаты");
		return findBoss(h, level, AABB.of(template.getBoundingBox(settings, pos)));
	}

	private static LivingEntity findBoss(GameTestHelper h, ServerLevel level, AABB bounds) {
		var bosses = level.getEntitiesOfClass(LivingEntity.class, bounds,
				mob -> BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString().equals("aether_ii:slider"));
		h.assertValueEqual(bosses.size(), 1, "Slider в комнате");
		var boss = bosses.getFirst();
		var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		boss.saveWithoutId(data);
		h.assertTrue(data.buildResult().contains("Dungeon"), "Нет привязки к комнате");
		return boss;
	}

	// Ищем данж тем же генератором, которым пользуется сервер. До загрузки
	// чанков известны координаты стартового чанка, но не расположение зала.
	private static LivingEntity naturalBoss(GameTestHelper h, ServerLevel level) {
		var ruins = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse("aether_ii:sentry_ruins")));
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(ruins),
				new BlockPos(1500, 100, 1500), 24, false);
		h.assertTrue(found != null, "Не найдены естественные руины");
		var pos = found.getFirst();
		var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS, true);
		var start = chunk.getStartForStructure(ruins.value());
		h.assertTrue(start != null && start.isValid(), "Нет начала руин");
		var bounds = start.getPieces().stream().filter(piece -> BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType())
				.equals(Identifier.parse("aether_ii:srbossroom"))).findFirst().orElseThrow().getBoundingBox();
		for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++) {
			for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++) level.getChunk(x, z);
		}
		return findBoss(h, level, AABB.of(bounds));
	}

	private static void enter(GameTestHelper h, ServerLevel level, LivingEntity boss, ServerPlayer player) {
		h.assertTrue(player.teleportTo(level, boss.getX() + 2, boss.getY(), boss.getZ(), Set.of(), 0, 0, true), "Вход в зал");
		player.setItemInHand(MAIN_HAND, item("aether_ii:zanite_pickaxe"));
	}

	private static void fight(GameTestHelper h, ServerLevel level, LivingEntity boss, ServerPlayer player) {
		enter(h, level, boss, player);
		var source = level.damageSources().playerAttack(player);
		boss.hurtServer(level, source, 5);
		h.assertTrue(boss.isAlive(), "Slider погиб до начала боя");
		boss.hurtServer(level, source, 1000);
		h.assertTrue(boss.isDeadOrDying(), "Не удалось победить Slider");
	}

	private static int drops(ServerLevel level, LivingEntity boss) {
		return level.getEntitiesOfClass(ItemEntity.class, boss.getBoundingBox().inflate(10)).stream()
				.map(ItemEntity::getItem).filter(s -> s.is(eye(REQUIRED).getItem())).mapToInt(ItemStack::getCount).sum();
	}

	private static boolean savedFlag(ServerLevel level) throws IOException {
		var server = level.getServer();
		var storage = server.getDataStorage();
		server.getScoreboard().storeToSaveDataIfDirty(storage.computeIfAbsent(ScoreboardSaveData.TYPE));
		storage.saveAndJoin();
		var file = server.getWorldPath(LevelResource.ROOT).resolve("data/minecraft/scoreboard.dat");
		var tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		var scores = tag.read("data", ScoreboardSaveData.Packed.CODEC).orElseThrow().scores();
		return scores.stream().anyMatch(score -> score.owner().equals("#exotic_eye")
				&& score.objective().equals("tlr_eyes") && score.score().value() == 1);
	}

	private static boolean savedVictory(ServerLevel level, LivingEntity boss) throws IOException {
		var server = level.getServer();
		server.overworld().getDataStorage().saveAndJoin();
		var file = server.getWorldPath(LevelResource.ROOT).resolve("dimensions/minecraft/overworld/data/fabric/attachments.dat");
		var tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		return tag.getCompound("data").orElseThrow().getCompound("fabric:attachments").orElseThrow()
				.read("sbs_core:slider_rewards", Codec.STRING.listOf()).orElseThrow().contains(boss.getUUID().toString());
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void makePlate(GameTestHelper h, Team team, String input) {
		var level = h.getLevel();
		var pos = h.absolutePos(new BlockPos(0, 1, 0));
		var altar = BuiltInRegistries.BLOCK.getValue(Identifier.parse("aether_ii:altar"));
		var state = altar.defaultBlockState();
		level.setBlockAndUpdate(pos, state);
		var entity = level.getBlockEntity(pos);
		var slots = (net.minecraft.world.Container) entity;
		var ticker = state.getTicker(level, (net.minecraft.world.level.block.entity.BlockEntityType) entity.getType());
		var plate = item("aether_ii:gravitite_plate");
		slots.setItem(9, plate.copy());
		ticker.tick(level, pos, state, entity);
		h.assertValueEqual(team.score("gravitite"), 0, "Предмет в выходном слоте не означает завершение рецепта");
		slots.setItem(9, ItemStack.EMPTY);
		slots.setItem(0, item(input));
		for (int i = 1; i <= 4; i++) slots.setItem(i, item("aether_ii:ambrosium_shard"));
		for (int i = 0; i < 199; i++) ticker.tick(level, pos, state, entity);
		h.assertValueEqual(team.score("gravitite"), 0, "Зачёт до завершения");
		ticker.tick(level, pos, state, entity);
		h.assertValueEqual(team.score("gravitite"), 1, "Рецепт алтаря не зачтён");
		h.assertTrue(slots.getItem(9).is(plate.getItem()) && slots.getItem(9).getCount() == 1, "Пропала пластина");
		slots.removeItem(9, 1);
		level.removeBlock(pos, false);
	}

	@GameTest
	public void requireAltarBeforeWaking(GameTestHelper h) {
		if (ACTIVE) try (var team = new Team(h)) {
			var level = isles(h);
			var user = player(h);
			var boss = room(h, level, 480);
			enter(h, level, boss, user);
			user.getInventory().add(item("aether_ii:gravitite_plate"));
			boss.hurtServer(level, level.damageSources().playerAttack(user), 1000);
			h.assertTrue(boss.isAlive() && boss.getHealth() == boss.getMaxHealth(), "Босс уязвим до активации алтаря");
			h.assertValueEqual(team.score(REQUIRED), 0, "Выдано Око за пропуск алтаря");
			h.assertValueEqual(team.score("gravitite"), 0, "Подобранная пластина открыла бой");
			makePlate(h, team, "aether_ii:inert_gravitite");
			var partner = player(h);
			fight(h, level, boss, partner);
			h.assertValueEqual(team.score(REQUIRED), 1, "Напарник без пластины не получил победу");
			h.assertValueEqual(team.score("gravitite"), 1, "Флаг мира исчез после победы");
		}
		h.succeed();
	}

	@GameTest
	public void islesLoadout(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var user = player(h);
			user.setItemSlot(EquipmentSlot.HEAD, item("aether_ii:gravitite_helmet"));
			user.setItemSlot(EquipmentSlot.CHEST, item("aether_ii:gravitite_chestplate"));
			user.setItemSlot(EquipmentSlot.LEGS, item("aether_ii:gravitite_leggings"));
			user.setItemSlot(EquipmentSlot.FEET, item("aether_ii:gravitite_boots"));
			user.setItemInHand(MAIN_HAND, item("aether_ii:gravitite_pickaxe"));
			user.doTick();
			h.assertValueEqual(user.getArmorValue(), 20, "Вне островов обычный гравитит");
			for (int repeat = 0; repeat < 2; repeat++) {
				h.assertTrue(user.teleportTo(level, 80, 175, 80, Set.of(), 0, 0, true), "Вход в Aether");
				user.doTick();
				h.assertValueEqual(user.getArmorValue(), 22, "Защита гравитита на островах");
				h.assertValueEqual(user.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 12.0, "Твёрдость на островах");
				h.assertValueEqual(user.getAttributeValue(Attributes.ATTACK_DAMAGE), 7.0, "Бонус кирки");
				h.assertTrue(user.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) > 1.29, "Ускорение добычи");
				user.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
				user.setItemInHand(MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
				user.doTick();
				h.assertValueEqual(user.getAttributeValue(Attributes.ARMOR), 19.5, "Смешанная броня");
				h.assertValueEqual(user.getAttributeValue(Attributes.ATTACK_DAMAGE), 5.0, "Бонус остался после смены кирки");
				user.setItemSlot(EquipmentSlot.CHEST, item("aether_ii:gravitite_chestplate"));
				user.setItemInHand(MAIN_HAND, item("aether_ii:gravitite_pickaxe"));
				user.doTick();
				h.assertTrue(user.teleportTo(h.getLevel(), 0, 175, 0, Set.of(), 0, 0, true), "Выход из Aether");
				h.assertValueEqual(user.getArmorValue(), 20, "Бонус остался после выхода");
				h.assertValueEqual(user.getAttributeValue(Attributes.ATTACK_DAMAGE), 5.0, "Сила кирки на выходе");
				h.assertValueEqual(user.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), 1.0, "Скорость на выходе");
			}
		}
		h.succeed();
	}

	@GameTest
	public void stellarEquipment(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var user = player(h);
			// Простой железный предмет не должен получать бонус Stellarity.
			user.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
			user.doTick();
			h.assertValueEqual(user.getArmorValue(), 6, "Обычное железо");
			var chest = new ItemStack(Items.IRON_CHESTPLATE);
			chest.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, Identifier.parse("stellarity:champion_chestplate"));
			var data = new net.minecraft.nbt.CompoundTag();
			data.putString("stellarity:item", "champion_chestplate");
			chest.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
					net.minecraft.world.item.component.CustomData.of(data));
			user.setItemSlot(EquipmentSlot.CHEST, chest);
			user.doTick();
			h.assertValueEqual(user.getAttributeValue(Attributes.ARMOR), 8.75, "Одна часть Champion");
			var split = chest.copy();
			split.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
					chest.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS).withModifierAdded(
							Attributes.ARMOR, new net.minecraft.world.entity.ai.attributes.AttributeModifier(
									Identifier.parse("sbs_core:extra_half"), 0.5,
									net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
							net.minecraft.world.entity.EquipmentSlotGroup.CHEST));
			user.setItemSlot(EquipmentSlot.CHEST, split);
			user.doTick();
			h.assertValueEqual(user.getAttributeValue(Attributes.ARMOR), 8.75, "Второй модификатор той же вещи");
			user.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			user.doTick();
			h.assertValueEqual(user.getArmorValue(), 0, "После снятия нет бонуса");
			var hit = user.damageSources().dragonBreath();
			h.assertValueEqual(io.github.iddqdexe.sbscore.eyes.CombatGear.shieldScale(user, hit), 0.25F, "Щит в обычном мире");
			h.assertValueEqual(io.github.iddqdexe.sbscore.eyes.CombatGear.shieldScale(user, user.damageSources().fall()),
					1.0F, "Защита от падения не меняется");
			h.assertTrue(user.teleportTo(isles(h), 80, 175, 80, Set.of(), 0, 0, true), "Вход в Aether");
			h.assertValueEqual(io.github.iddqdexe.sbscore.eyes.CombatGear.shieldScale(user, hit), 0.10F, "Щит в Aether");
		}
		h.succeed();
	}

	@GameTest
	public void sliderParticipants(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var solo = room(h, level, 576);
			var user = player(h);
			enter(h, level, solo, user);
			solo.hurtServer(level, level.damageSources().playerAttack(user), 5);
			h.assertValueEqual(solo.getHealth(), 385.0F, "Один участник");
			var pair = room(h, level, 624);
			var partner = player(h);
			enter(h, level, pair, user);
			enter(h, level, pair, partner);
			pair.hurtServer(level, level.damageSources().playerAttack(user), 5);
			h.assertValueEqual(pair.getHealth(), 490.0F, "Два участника");
			h.assertValueEqual(io.github.iddqdexe.sbscore.eyes.IslandBalance.scaledHealth(pair, pair.getHealth()),
					350.0F, "Расчёт разгона");
			partner.teleportTo(h.getLevel(), 0, 175, 0, Set.of(), 0, 0, true);
			pair.damageCooldownTime = 0;
			pair.hurtServer(level, level.damageSources().playerAttack(user), 5);
			h.assertValueEqual(pair.getMaxHealth(), 490.0F, "Размер боя изменился на ходу");
			h.assertTrue(pair.getHealth() < 490.0F, "Кирка не наносит урон");
		}
		h.succeed();
	}

	@GameTest
	public void rewardFirstAndLast(GameTestHelper h) throws IOException {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var winner = player(h);
			var partner = player(h);
			for (int slot : new int[]{0, 5, 11}) {
				var boss = slot == 0 ? naturalBoss(h, level) : room(h, level, slot == 5 ? 0 : 48);
				fight(h, level, boss, winner);
				h.assertValueEqual(team.score(REQUIRED), 1, "Командная победа Slider");
				var inventory = winner.getInventory();
				var rewardItem = eye(REQUIRED).getItem();
				h.assertValueEqual(inventory.countItem(rewardItem), 1, "Гарантированная награда в инвентаре");
				h.assertValueEqual(drops(level, boss), 0, "Второй дроп");
				h.assertTrue(savedFlag(level), "Нет флага в scoreboard.dat");
				h.assertTrue(savedVictory(level, boss), "Нет записи о победе на диске");
				var reward = inventory.getNonEquipmentItems().stream().filter(s -> s.is(rewardItem)).findFirst().orElseThrow().split(1);
				var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
				var saved = ItemStack.CODEC.encodeStart(ops, reward).getOrThrow();
				partner.setItemInHand(MAIN_HAND, reward);
				var profile = partner.getGameProfile();
				level.getServer().getPlayerList().remove(partner);
				partner = connect(h, profile);
				h.assertValueEqual(team.score(REQUIRED), 1, "Открытие после перезахода");
				var restored = partner.getMainHandItem().split(1);
				h.assertTrue(restored.is(rewardItem), "Око не пережило перезаход напарника");
				var ring = new Ring(h, h.absolutePos(new BlockPos(3, 2 + slot, 3)));
				for (int i = 0; i < 12; i++) {
					ring.insert(partner, i, i == slot ? restored : eye(OTHERS.get(i < slot ? i : i - 1)));
					if (i == slot && slot == 0) {
						var pos = ring.slots.getFirst();
						var state = ring.level.getBlockState(pos);
						var access = ring.level.registryAccess();
						var tag = ring.level.getBlockEntity(pos).saveWithFullMetadata(access);
						ring.level.removeBlockEntity(pos);
						ring.level.setBlockEntity(BlockEntity.loadStatic(pos, state, tag, access));
					}
					ring.assertPortal(i == 11);
				}
				var portal = (EndPortalBlock) Blocks.END_PORTAL;
				for (var pos : BlockPos.betweenClosed(ring.center.offset(-1, 0, -1), ring.center.offset(1, 0, 1))) {
					h.assertTrue(portal.getPortalDestination(ring.level, partner, pos) != null, "Закрыт вход " + pos);
				}
				team.set("magical_eye", 0);
				h.assertTrue(portal.getPortalDestination(ring.level, partner, ring.center) == null, "Вход без рейда");
				team.set("magical_eye", 1);
				h.assertTrue(savedFlag(level), "После установки исчез флаг мира");
				h.assertTrue(!savedVictory(level, boss), "На диске осталась использованная награда");
				// После потери поля и замены одной рамки награда в другом блоке остаётся действительной.
				var pos = ring.slots.get(1);
				ring.level.setBlockAndUpdate(pos, Blocks.END_PORTAL_FRAME.defaultBlockState()
						.setValue(EndPortalFrameBlock.FACING, Direction.SOUTH));
				ring.level.removeBlock(ring.center, false);
				ring.insert(partner, 1, eye("cryptic_eye"));
				ring.assertPortal(true);

				var other = new Ring(h, ring.center.above(16));
				other.click(partner, 0, ItemStack.CODEC.parse(ops, saved).getOrThrow());
				h.assertTrue(!other.filled(0), "Повторно засчитана копия награды");
				for (int i = 0; i < 11; i++) other.insert(partner, i, eye(OTHERS.get(i)));
				other.click(partner, 11, eye("cryptic_eye"));
				h.assertTrue(!other.filled(11), "Засчитано око из другого портала");
				other.assertPortal(false);
			}
		}
		h.succeed();
	}

	@GameTest
	public void missingGuardian(GameTestHelper h) {
		if (ACTIVE) try (var team = new Team(h)) {
			team.set("gravitite", 1);
			OTHERS.stream().filter(name -> !name.equals("guardian_eye")).forEach(name -> team.set(name, 1));
			var level = isles(h);
			var winner = player(h);
			var partner = player(h);
			var ring = new Ring(h);
			fight(h, level, room(h, level, 288), winner);
			var reward = winner.getInventory().getNonEquipmentItems().stream()
					.filter(s -> s.is(eye(REQUIRED).getItem())).findFirst().orElseThrow().split(1);
			ring.insert(partner, 0, reward);
			for (int i = 0; i < 10; i++) ring.insert(partner, i + 1, eye(OTHERS.get(i)));
			var extra = eye("evil_eye");
			ring.click(partner, 11, extra);
			h.assertTrue(!ring.level.getBlockState(ring.center).is(Blocks.END_PORTAL),
					"Портал открылся без победы над Древним стражем");
			h.assertTrue(!ring.filled(11) && extra.getCount() == 1, "Потрачено последнее место Древнего стража");
			team.set("guardian_eye", 1);
			team.set("old_eye", 0);
			var old = eye("guardian_eye");
			ring.click(partner, 11, old);
			h.assertTrue(!ring.filled(11) && !old.isEmpty(), "Засчитано старое око без достижения");
			team.set("old_eye", 1);
			ring.insert(partner, 11, eye("guardian_eye"));
			ring.assertPortal(true);
		}
		h.succeed();
	}

	@GameTest
	public void recoverLast(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var winner = player(h);
			var partner = player(h);
			for (int i = 0; i < 11; i++) ring.insert(partner, i, eye(OTHERS.get(i)));
			var price = new ItemStack(Items.ENDER_EYE, 2);
			partner.setShiftKeyDown(true);
			ring.click(partner, 11, price);
			ring.click(partner, 11, price);
			h.assertTrue(!ring.filled(11) && price.getCount() == 2, "Получено незаработанное око");
			var isles = isles(h);
			fight(h, isles, room(h, isles, 336), winner);
			var real = winner.getInventory().getNonEquipmentItems().stream()
					.filter(s -> s.is(eye(REQUIRED).getItem())).findFirst().orElseThrow();
			real.shrink(1);
			// Серверный путь /reload с текущим набором пакетов, пока в кольце 11 глаз.
			var server = ring.level.getServer();
			var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
			server.managedBlock(reload::isDone);
			reload.join();
			h.assertValueEqual(team.score(REQUIRED), 1, "Потерян флаг победы при /reload");
			h.assertValueEqual(team.score("gravitite"), 1, "Сброшено пробуждение при /reload");
			h.assertValueEqual(team.score("enabled"), 1, "Сброшены правила при /reload");
			partner.overlay = null;
			ring.click(partner, 11, price);
			h.assertTrue(!ring.filled(11) && price.getCount() == 2 && partner.overlay != null, "Расход до подтверждения");
			ring.click(partner, 11, price);
			h.assertTrue(ring.filled(11) && price.getCount() == 1, "Не восстановлено потерянное око Slider");
			ring.assertPortal(true);
			h.assertValueEqual(partner.getInventory().countItem(eye(REQUIRED).getItem()), 0, "Бесплатная копия");
			partner.stepInto(ring.center);
			h.assertTrue(partner.level().dimension() == Level.END, "Игрок не перешёл в Энд");
		}
		h.succeed();
	}

	@GameTest
	public void fullInventory(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var user = player(h);
			var boss = room(h, level, 144);
			user.getInventory().getNonEquipmentItems().replaceAll(slot -> new ItemStack(Items.STONE, 64));
			fight(h, level, boss, user);
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()), 0, "Нет места");
			h.assertValueEqual(drops(level, boss), 1, "При полном инвентаре нужна ровно одна награда на земле");
		}
		h.succeed();
	}

	@GameTest
	public void lethalFirstHit(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var user = player(h);
			var boss = room(h, level, 192);
			enter(h, level, boss, user);
			boss.hurtServer(level, level.damageSources().playerAttack(user), 1000);
			h.assertTrue(boss.isDeadOrDying(), "Удар не был смертельным");
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()), 1, "Награда за смертельный первый удар");
			h.assertValueEqual(drops(level, boss), 0, "Повторная награда");
		}
		h.succeed();
	}

	@GameTest
	public void commandAfterHit(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var user = player(h);
			var boss = room(h, level, 240);
			enter(h, level, boss, user);
			boss.hurtServer(level, level.damageSources().playerAttack(user), 5);
			boss.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
			h.assertTrue(boss.isDeadOrDying(), "Не выполнена команда убийства");
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()) + drops(level, boss), 0, "Командное убийство");
			h.assertValueEqual(team.score(REQUIRED), 0, "Ложный командный флаг");
		}
		h.succeed();
	}

	@GameTest
	public void rewardWithoutDungeon(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var user = player(h);
			var type = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse("aether_ii:slider")).orElseThrow().value();
			var boss = (LivingEntity) type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
			boss.setPos(20, 200, 20);
			h.assertTrue(level.addFreshEntity(boss), "Не создался Slider без комнаты");
			fight(h, level, boss, user);
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()) + drops(level, boss), 1, "Победа без Dungeon");
			h.assertValueEqual(team.score(REQUIRED), 1, "Не зачтена победа без Dungeon");
		}
		h.succeed();
	}

	@GameTest
	public void noOverworldReward(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = h.getLevel();
			var user = player(h);
			var boss = room(h, level, 0);
			fight(h, level, boss, user);
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()) + drops(level, boss), 0, "Вне Holy Isles");
			h.assertValueEqual(team.score(REQUIRED), 0, "Ложный командный флаг");
		}
		h.succeed();
	}

	@GameTest
	public void noInactiveReward(GameTestHelper h) {
		if (AETHER) try (var team = new Team(h)) {
			// Даже ошибочная единица не включает механику без полного набора модов.
			if (ACTIVE) team.set("enabled", 0);
			var level = isles(h);
			var user = player(h);
			var boss = room(h, level, 384);
			fight(h, level, boss, user);
			h.assertValueEqual(team.score(REQUIRED), 0, "Победа до включения правил");
			if (ENDREM) {
				h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()) + drops(level, boss), 0,
						"Преждевременная выдача награды");
			}
		}
		h.succeed();
	}

	@GameTest
	public void noCreativeVictory(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var level = isles(h);
			var user = player(h);
			var boss = room(h, level, 96);
			user.setGameMode(GameType.CREATIVE);
			fight(h, level, boss, user);
			h.assertValueEqual(user.getInventory().countItem(eye(REQUIRED).getItem()) + drops(level, boss), 0, "Креатив");
			h.assertValueEqual(team.score(REQUIRED), 0, "Ложный командный флаг");
		}
		h.succeed();
	}
}

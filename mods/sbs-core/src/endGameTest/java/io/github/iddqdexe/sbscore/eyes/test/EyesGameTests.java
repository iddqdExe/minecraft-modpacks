package io.github.iddqdexe.sbscore.eyes.test;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.EndPortalFrameBlock.FACING;
import static net.minecraft.world.level.block.EndPortalFrameBlock.HAS_EYE;

public class EyesGameTests {
	static final boolean ENDREM = FabricLoader.getInstance().isModLoaded("endrem");
	static final boolean AETHER = FabricLoader.getInstance().isModLoaded("aether_ii");
	static final boolean MEKANISM = FabricLoader.getInstance().isModLoaded("mekanism");
	static final boolean ACTIVE = ENDREM && AETHER && MEKANISM;
	static final String REQUIRED = "exotic_eye";
	static final List<String> OTHERS = List.of("old_eye", "nether_eye", "cold_eye", "rogue_eye",
			"black_eye", "magical_eye", "lost_eye", "corrupted_eye", "wither_eye", "witch_eye",
			"guardian_eye", "evil_eye", "undead_eye", "cursed_eye", "cryptic_eye");

	static ItemStack item(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.parse(id)).orElseThrow().value());
	}

	static ItemStack eye(String name) {
		return item("endrem:" + name);
	}

	static TestPlayer player(GameTestHelper h) {
		var id = UUID.randomUUID();
		return connect(h, new GameProfile(id, "Eyes" + id.toString().substring(0, 8)));
	}

	// У makeMockServerPlayerInLevel в 26.3 gameMode() всегда CREATIVE.
	// Подключаем обычного ServerPlayer к игровому серверу через канал в памяти.
	static TestPlayer connect(GameTestHelper h, GameProfile profile) {
		var level = h.getLevel();
		var server = level.getServer();
		var login = CommonListenerCookie.createInitial(profile, false);
		var player = new TestPlayer(level, login);
		server.getPlayerList().loadPlayerData(new NameAndId(profile)).ifPresent(tag ->
				player.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag)));
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, login);
		player.setGameMode(GameType.SURVIVAL);
		h.assertTrue(!player.isCreative() && !player.isSpectator(), "Не удалось включить выживание");
		return player;
	}

	static final class TestPlayer extends ServerPlayer {
		Component overlay;

		TestPlayer(ServerLevel level, CommonListenerCookie login) {
			super(level.getServer(), level, login.gameProfile(), login.clientInformation());
		}

		@Override
		public void sendOverlayMessage(Component message) {
			overlay = message;
			super.sendOverlayMessage(message);
		}

		void stepInto(BlockPos pos) {
			setPos(pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5);
			level().getBlockState(pos).entityInside(level(), pos, this, InsideBlockEffectApplier.NOOP, true);
			handlePortal();
		}
	}

	@GameTest
	public void expectedMods(GameTestHelper h) {
		String actual = ENDREM ? (AETHER ? "both" : "endrem") : (AETHER ? "aether" : "none");
		h.assertValueEqual(actual, System.getProperty("eyes.expect"), "Состав стенда");
		if (Boolean.getBoolean("eyes.testMarker")) h.assertTrue(MEKANISM, "Нет тестовой записи Mekanism");
		if (ENDREM) {
			h.assertValueEqual(FabricLoader.getInstance().getModContainer("endrem").orElseThrow()
					.getMetadata().getVersion().getFriendlyString(), "6.2.2", "Версия End Remastered");
		}
		h.succeed();
	}

	@GameTest
	public void vanillaPrice(GameTestHelper h) {
		var level = h.getLevel();
		var input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.BLAZE_POWDER)));
		var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
		h.assertTrue(recipe.value().assemble(input).is(Items.ENDER_EYE), "Нет ванильного рецепта ока");
		h.succeed();
	}

	@GameTest
	public void protectedSearch(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var a = player(h);
			for (var name : List.of("old_eye", "wither_eye", REQUIRED)) {
				var stack = eye(name);
				a.setItemInHand(MAIN_HAND, stack);
				var result = a.gameMode.useItem(a, h.getLevel(), stack, MAIN_HAND);
				h.assertTrue(result == InteractionResult.FAIL && !stack.isEmpty(), "Разрешён бросок " + name);
			}
		}
		h.succeed();
	}

	@GameTest
	public void onlyRewardRecipe(GameTestHelper h) {
		var level = h.getLevel();
		var recipes = level.getServer().getRecipeManager();
		for (String name : List.of(REQUIRED, "undead_eye", "witch_eye")) {
			boolean present = recipes.byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("endrem:" + name))).isPresent();
			h.assertValueEqual(present, ENDREM, name);
		}
		var input = CraftingInput.of(3, 3, Stream.of(Items.BUBBLE_CORAL, Items.CONDUIT, Items.FIRE_CORAL,
				Items.GLOW_INK_SAC, Items.ENDER_EYE, Items.GLOW_INK_SAC, Items.HORN_CORAL, Items.CONDUIT,
				Items.TUBE_CORAL).map(ItemStack::new).toList());
		var expected = ENDREM && !ACTIVE;
		try (var team = new Team(h)) {
			h.assertValueEqual(recipes.getRecipeFor(RecipeType.CRAFTING, input, level).isPresent(), expected, "Крафт из кораллов");
			team.set("enabled", 0);
			h.assertValueEqual(recipes.getRecipeFor(RecipeType.CRAFTING, input, level).isPresent(), ENDREM, "Крафт при выключенных правилах");
		}
		h.succeed();
	}

	@GameTest
	public void vanillaFrame(GameTestHelper h) {
		try (var team = new Team(h)) {
			var ring = new Ring(h);
			var user = player(h);
			for (int i = 0; i < 12; i++) {
				ring.click(user, i, new ItemStack(Items.ENDER_EYE));
				h.assertValueEqual(user.getMainHandItem().isEmpty(), !ENDREM, "Расход ванильного глаза");
			}
			ring.assertPortal(!ENDREM);
		}
		h.succeed();
	}

	@GameTest
	public void prefilledStronghold(GameTestHelper h) {
		try (var team = new Team(h)) {
			var level = h.getLevel();
			var start = h.absolutePos(new BlockPos(0, 30, 0));
			var end = start.offset(10, 7, 15);
			var bounds = BoundingBox.fromCorners(start, end);
			var room = new StrongholdPieces.PortalRoom(1, bounds, Direction.SOUTH);
			// Воспроизводим редчайший вариант генерации с 12 заполненными рамками.
			var random = new LegacyRandomSource(1) {
				@Override public float nextFloat() { return 0.99f; }
			};
			room.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), random,
					bounds, new ChunkPos(start.getX() >> 4, start.getZ() >> 4), start);
			int frames = 0;
			int opened = 0;
			for (var pos : BlockPos.betweenClosed(start, end)) {
				var state = level.getBlockState(pos);
				if (state.is(Blocks.END_PORTAL_FRAME)) frames++;
				if (state.is(Blocks.END_PORTAL)) opened++;
			}
			h.assertValueEqual(frames, 12, "Генерация крепости");
			h.assertValueEqual(opened, ENDREM ? 0 : 9, "Самооткрытие портала");
		}
		h.succeed();
	}

	@GameTest
	public void twelfthWithoutVictory(GameTestHelper h) throws IOException {
		if (ENDREM) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			for (int i = 0; i < 11; i++) ring.insert(user, i, eye(OTHERS.get(i)));
			ring.assertPortal(false);
			var stack = eye(OTHERS.get(11)).copyWithCount(2);
			var result = ring.click(user, 11, stack);
			ring.assertPortal(!ACTIVE);
			h.assertValueEqual(stack.getCount(), ACTIVE ? 2 : 1, "Расход двенадцатого глаза без победы");
			h.assertValueEqual(ring.filled(11), !ACTIVE, "Последняя рамка");
			if (ACTIVE) {
				h.assertTrue(result == InteractionResult.FAIL, "Нужен явный отказ");
				h.assertTrue(user.overlay != null && user.overlay.getContents() instanceof TranslatableContents,
						"Нет переводимой подсказки");
				var hint = (TranslatableContents) user.overlay.getContents();
				h.assertValueEqual(hint.getArgs().length, 1, "Название ока в подсказке");
				var core = FabricLoader.getInstance().getModContainer("sbs_core").orElseThrow();
				for (String lang : List.of("ru_ru", "en_us")) {
					var path = core.findPath("assets/sbs_core/lang/" + lang + ".json").orElseThrow();
					var text = JsonParser.parseString(Files.readString(path)).getAsJsonObject().get(hint.getKey()).getAsString();
					h.assertTrue(text.contains("%s") && text.contains(lang.equals("ru_ru") ? "Слайдер" : "Slider"), lang);
				}
			}
		}
		h.succeed();
	}

	@GameTest
	public void unearnedEye(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			team.set(REQUIRED, 1);
			for (GameType type : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
				user.setGameMode(type);
				ring.click(user, 0, eye(REQUIRED));
				h.assertTrue(!ring.filled(0) && !user.getMainHandItem().isEmpty(), "Засчитано обычное око " + type);
			}
		}
		h.succeed();
	}

	@GameTest
	public void duplicateAndRemoval(GameTestHelper h) {
		if (ENDREM) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			var pos = ring.slots.getFirst();
			ring.level.setBlockAndUpdate(pos, ring.level.getBlockState(pos).setValue(HAS_EYE, true));
			ring.click(user, 0, eye("old_eye"));
			h.assertTrue(!ring.filled(0) && !user.getMainHandItem().isEmpty(), "Снятие ванильного глаза");
			ring.insert(user, 0, eye("old_eye"));
			ring.click(user, 1, eye("old_eye"));
			h.assertTrue(!ring.filled(1) && !user.getMainHandItem().isEmpty(), "Повтор глаза");
			ring.click(user, 0, eye("cold_eye"));
			h.assertTrue(ring.filled(0) && !user.getMainHandItem().isEmpty(), "Замена вставленного глаза");
		}
		h.succeed();
	}

	@GameTest
	public void malformed(GameTestHelper h) {
		if (ENDREM) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			var pos = ring.slots.getLast();
			ring.level.setBlockAndUpdate(pos, ring.level.getBlockState(pos).setValue(FACING, Direction.SOUTH));
			ring.click(user, 0, eye("old_eye"));
			h.assertTrue(!ring.filled(0) && !user.getMainHandItem().isEmpty(), "Рамка смотрит наружу");
			ring.assertPortal(false);
		}
		h.succeed();
	}

	@GameTest
	public void unrelatedRingAbove(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			new Ring(h, ring.center.above(3));
			ring.level.removeBlock(ring.slots.getLast(), false);
			ring.click(user, 0, eye("old_eye"));
			h.assertTrue(!ring.filled(0) && !user.getMainHandItem().isEmpty(), "Чужая рамка разрешила вставку");
		}
		h.succeed();
	}

	@GameTest
	public void cornerDoesNotCount(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			ring.insert(user, 0, eye("old_eye"));
			ring.moveToCorner(0);
			ring.insert(user, 1, eye("old_eye"));
		}
		h.succeed();
	}

	@GameTest
	public void eightOptionalAcrossPlayers(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var other = new Ring(h, ring.center.above(3));
			var a = player(h);
			var b = player(h);
			var alternatives = OTHERS.stream().filter(id -> !List.of("magical_eye", "guardian_eye", "wither_eye").contains(id)).toList();
			for (int i = 0; i < 7; i++) ring.insert(a, i, eye(alternatives.get(i)));
			var tick = ring.level.getGameTime();
			ring.insert(a, 7, eye(alternatives.get(7)));
			var ninth = eye(alternatives.get(8));
			ring.click(b, 8, ninth);
			h.assertValueEqual(ring.level.getGameTime(), tick, "Игроки не в одном тике");
			h.assertTrue(!ring.filled(8) && ninth.getCount() == 1, "Не осталось четырёх мест");
			other.insert(b, 0, ninth);
			other.insert(a, 1, eye(alternatives.get(0)));
			ring.insert(b, 8, eye("wither_eye"));
			ring.insert(b, 9, eye("magical_eye"));
			ring.insert(b, 10, eye("guardian_eye"));
			ring.assertPortal(false);
		}
		h.succeed();
	}

	@GameTest
	public void exactFlagsAndSavedFrames(GameTestHelper h) {
		if (ACTIVE) try (var team = new Team(h)) {
			var ring = new Ring(h);
			var a = player(h);
			team.set("endrem:wither_eye", 1);
			team.set("wither_eye_extra", 1);
			team.set("old_eye", 1);
			for (int value : new int[]{0, 2, -1}) {
				team.set("wither_eye", value);
				ring.click(a, 0, eye("wither_eye"));
				h.assertTrue(!ring.filled(0) && !a.getMainHandItem().isEmpty(), "Неточный флаг " + value);
			}
			ring.click(a, 0, eye("magical_eye"));
			h.assertTrue(!ring.filled(0) && !a.getMainHandItem().isEmpty(), "Обычная добыча без победы в рейде");
			ring.insert(a, 0, eye("old_eye"));
			team.set("old_eye", 0);
			team.set("wither_eye", 1);
			ring.click(a, 1, eye("wither_eye"));
			h.assertTrue(!ring.filled(1) && !a.getMainHandItem().isEmpty(), "Старый глаз без флага");
			team.set("old_eye", 1);
			team.set(REQUIRED, 1);
			for (var invalid : List.of("other:old_eye", "old_eye_extra", REQUIRED)) {
				ring.rewrite(0, invalid);
				ring.click(a, 1, eye("wither_eye"));
				h.assertTrue(!ring.filled(1) && !a.getMainHandItem().isEmpty(), "Неверная запись " + invalid);
			}
		}
		h.succeed();
	}

	@GameTest
	public void integrationOff(GameTestHelper h) {
		if (ENDREM) {
			var ring = new Ring(h);
			var a = player(h);
			try (var team = new Team(h)) {
				team.beforeLoad(() -> {
					ring.insert(a, 0, eye(OTHERS.getFirst()));
					h.assertTrue(ring.level.getServer().getScoreboard().getObjective("tlr_eyes") == null,
							"Создан чужой objective");
				});
				team.set("enabled", 0);
				for (int i = 1; i < 12; i++) ring.insert(a, i, eye(OTHERS.get(i)));
				ring.assertPortal(true);
			}
		}
		h.succeed();
	}

	@GameTest
	public void existingPortal(GameTestHelper h) {
		if (ACTIVE) try (var team = Team.opened(h)) {
			var ring = new Ring(h);
			var user = player(h);
			team.set("enabled", 0);
			for (int i = 0; i < 12; i++) ring.insert(user, i, eye(OTHERS.get(i)));
			ring.assertPortal(true);
			var portal = (EndPortalBlock) Blocks.END_PORTAL;
			var destination = portal.getPortalDestination(ring.level, user, ring.center);
			h.assertTrue(destination != null && destination.newLevel().dimension() == Level.END, "Вход без интеграции");
			team.set("enabled", 1);
			h.assertTrue(portal.getPortalDestination(ring.level, user, ring.center) == null, "Вход через старый портал без Slider");
			user.stepInto(ring.center);
			h.assertTrue(user.level() == ring.level, "Переход через старый портал");
			var end = ring.level.getServer().getLevel(Level.END);
			h.assertTrue(portal.getPortalDestination(end, user, ring.center) != null, "Заблокирован выход из Энда");
		}
		h.succeed();
	}

	static final class Ring {
		final GameTestHelper h;
		final ServerLevel level;
		final BlockPos center;
		final List<BlockPos> slots = new ArrayList<>();

		Ring(GameTestHelper h) {
			this(h, h.absolutePos(new BlockPos(3, 2, 3)));
		}

		Ring(GameTestHelper h, BlockPos center) {
			this.h = h;
			this.level = h.getLevel();
			this.center = center;
			for (Direction side : List.of(Direction.NORTH, Direction.EAST, Direction.WEST, Direction.SOUTH)) {
				for (int n = -1; n <= 1; n++) {
					var pos = center.relative(side, 2).relative(side.getClockWise(), n);
					slots.add(pos);
					level.setBlockAndUpdate(pos, Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(FACING, side.getOpposite()));
				}
			}
		}

		boolean filled(int slot) {
			return level.getBlockState(slots.get(slot)).getValue(HAS_EYE);
		}

		void rewrite(int slot, String name) {
			var pos = slots.get(slot);
			var state = level.getBlockState(pos);
			var tag = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
			tag.putString("eye_inside", name);
			level.removeBlockEntity(pos);
			level.setBlockEntity(BlockEntity.loadStatic(pos, state, tag, level.registryAccess()));
		}

		void moveToCorner(int slot) {
			var source = slots.get(slot);
			var target = center.offset(2, 0, 2);
			var state = level.getBlockState(source);
			var tag = level.getBlockEntity(source).saveWithFullMetadata(level.registryAccess());
			level.setBlockAndUpdate(target, state);
			level.setBlockEntity(BlockEntity.loadStatic(target, state, tag, level.registryAccess()));
			level.setBlockAndUpdate(source, Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(FACING, state.getValue(FACING)));
		}

		InteractionResult click(ServerPlayer player, int slot, ItemStack stack) {
			var pos = slots.get(slot);
			player.setPos(Vec3.atCenterOf(pos.above()));
			player.setItemInHand(MAIN_HAND, stack);
			var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
			return player.gameMode.useItemOn(player, level, stack, MAIN_HAND, hit);
		}

		void insert(ServerPlayer player, int slot, ItemStack stack) {
			click(player, slot, stack);
			h.assertTrue(filled(slot) && player.getMainHandItem().isEmpty(), "Не вставлено око " + (slot + 1));
		}

		void assertPortal(boolean open) {
			for (var pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
				h.assertValueEqual(level.getBlockState(pos).is(Blocks.END_PORTAL), open, "Поле портала " + pos);
			}
		}
	}
}

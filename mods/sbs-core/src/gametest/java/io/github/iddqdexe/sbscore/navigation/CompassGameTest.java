package io.github.iddqdexe.sbscore.navigation;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

public class CompassGameTest {
	@GameTest
	public void disabled(GameTestHelper test) {
		var level = test.getLevel();
		var login = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "Compass"), false);
		var user = new ServerPlayer(level.getServer(), level, login.gameProfile(), login.clientInformation()) {
			Component overlay;

			@Override
			public void sendOverlayMessage(Component message) {
				overlay = message;
			}
		};
		user.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COMPASS));
		user.setShiftKeyDown(true);
		UseItemCallback.EVENT.invoker().interact(user, level, InteractionHand.MAIN_HAND);
		test.assertTrue(user.overlay != null && user.overlay.getString().contains("mekanism"),
				"Без модов игрок не видит причину отключения компаса");
		test.succeed();
	}

	@GameTest
	public void strongholdRooms(GameTestHelper test) {
		var level = test.getLevel();
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		var stronghold = structures.getValueOrThrow(BuiltinStructures.STRONGHOLD);
		var origin = new BlockPos(50, -10, -100);
		var chunk = ChunkPos.containing(origin);
		var bounds = BoundingBox.fromCorners(origin, origin.offset(-46, 47, 46));
		// Только метаданные старта. Файлы шаблонов Stellarity стенду GameTest не нужны.
		Function<String, PoolElementStructurePiece> piece = id -> new PoolElementStructurePiece(
				level.getStructureTemplateManager(), StructurePoolElement.single(id).apply(StructureTemplatePool.Projection.RIGID),
				origin, 0, Rotation.CLOCKWISE_90, bounds, LiquidSettings.IGNORE_WATERLOGGING);
		var room = "stellarity:stronghold/portal_room";
		var image = piece.apply(room + "_image/slime");
		var nether = piece.apply(room + "_nether_portal/1");
		var other = piece.apply("other:stronghold/portal_room");
		var decoys = new StructureStart(stronghold, chunk, 0, new PiecesContainer(List.of(image, nether, other)));
		test.assertTrue(Destination.STRONGHOLD.waypoint(decoys) == null, "Нет зала с порталом Энда");

		record Variant(String suffix, BlockPos center) {}
		for (var variant : List.of(new Variant("", origin.offset(-14, 8, 11)),
				new Variant("_alt", origin.offset(-18, 8, 11)), new Variant("_alt_2", origin.offset(-23, 13, 23)))) {
			var hall = piece.apply(room + variant.suffix());
			var start = new StructureStart(stronghold, chunk, 0, new PiecesContainer(List.of(image, hall)));
			var actual = Destination.STRONGHOLD.waypoint(start);
			test.assertTrue(variant.center().equals(actual), room + variant.suffix() + " — получено " + actual);
		}
		test.succeed();
	}

	@GameTest
	public void access(GameTestHelper test) {
		// Не меняем табло мира, даже если на стенде уже есть машины или другие игроки.
		var board = new Scoreboard();
		test.assertFalse(TravelCompass.unlocked(board), "Без табло");
		test.assertTrue(board.getObjective("tlr_tech") == null, "Компас не создаёт табло");
		var tech = board.addObjective("tlr_tech", ObjectiveCriteria.DUMMY, Component.empty(),
				ObjectiveCriteria.RenderType.INTEGER, false, null);
		var five = board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#five"), tech);
		five.set(1);
		test.assertFalse(TravelCompass.unlocked(board), "Только линия");
		var reactor = board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#reactor"), tech);
		for (int x = 0; x <= 2; x++) {
			for (int y = 0; y <= 2; y++) {
				five.set(x);
				reactor.set(y);
				test.assertValueEqual(TravelCompass.unlocked(board), x == 1 && y == 1, "Флаги " + x + ", " + y);
			}
		}
		test.succeed();
	}

	@GameTest
	public void selection(GameTestHelper test) {
		var stack = new ItemStack(Items.COMPASS);
		var point = Optional.of(GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO));
		test.assertTrue(Destination.read(stack) == null, "Обычный компас");
		var ids = List.of("fortress", "monument", "outpost", "village", "sentry", "stronghold", "bastion");
		test.assertValueEqual(Destination.values().length, ids.size(), "Число целей");
		for (var target : Destination.values()) {
			Destination.switchTarget(stack);
			var data = stack.get(DataComponents.CUSTOM_DATA).copyTag();
			test.assertValueEqual(data.getStringOr("sbs_core:destination", ""), ids.get(target.ordinal()),
					"Порядок и ключ выбора");
			test.assertValueEqual(Destination.read(stack.copy()), target, "Выбор на предмете");
			var tracker = stack.get(DataComponents.LODESTONE_TRACKER);
			test.assertTrue(!tracker.tracked() && tracker.target().isEmpty(), "Нет старой стрелки");
			stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(point, false));
		}
		var bastion = Destination.read(stack);
		test.assertValueEqual(bastion.dimension, Level.NETHER, "Бастион в Незере");
		test.assertValueEqual(bastion.radius, Destination.FORTRESS.radius, "Радиус как у крепости Незера");
		var structures = test.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
		var remnant = structures.getOrThrow(BuiltinStructures.BASTION_REMNANT);
		test.assertValueEqual(bastion.structures(structures), Set.of(remnant), "Только развалины бастиона");
		Destination.switchTarget(stack);
		test.assertValueEqual(Destination.read(stack), Destination.FORTRESS, "Возврат к первой цели");
		stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(point, true));
		test.assertTrue(Destination.read(stack) == null, "Привязку к магнетиту сохраняем");
		test.succeed();
	}
}

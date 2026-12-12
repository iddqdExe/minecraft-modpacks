package io.github.iddqdexe.sbscore.portal;

import io.github.iddqdexe.sbscore.portal.mixin.PortalShapeAccess;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;

public final class AetherGate {
	private static final boolean ENABLED = FabricLoader.getInstance().isModLoaded("aether_ii")
			&& FabricLoader.getInstance().isModLoaded("mekanism");
	private static final Identifier ISLES = Identifier.parse("aether_ii:aether_holy_isles");
	private static final Identifier PORTAL = Identifier.parse("aether_ii:aether_portal");
	private static final Identifier CORE = Identifier.parse("mekanism:teleportation_core");
	private static final Identifier SKYROOT_WATER = Identifier.parse("aether_ii:skyroot_water_bucket");

	private AetherGate() {}

	public static void register() {
		if (ENABLED) UseBlockCallback.EVENT.register(AetherGate::use);
	}

	// Встречный портал создаёт AetherPortalForcer. Его и все способы возвращения с островов оставляем штатными.
	public static boolean restricts(Level level) {
		return ENABLED && !level.dimension().identifier().equals(ISLES);
	}

	private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (level.dimension() != Level.OVERWORLD || player.isSpectator() || !player.mayBuild()) {
			return InteractionResult.PASS;
		}
		var stack = player.getItemInHand(hand);
		var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
		boolean water = stack.is(Items.WATER_BUCKET) || SKYROOT_WATER.equals(item);
		if (!water && !CORE.equals(item)) return InteractionResult.PASS;

		var pos = hit.getBlockPos();
		if (!level.getBlockState(pos).is(Blocks.GLOWSTONE)) return InteractionResult.PASS;
		var shape = findFrame(level, pos, hit.getDirection());
		if (shape == null) return InteractionResult.PASS;

		// SUCCESS на клиенте отправляет клик серверу. Только сервер меняет мир и инвентарь.
		if (level instanceof ServerLevel server) {
			if (water) {
				player.sendOverlayMessage(Component.translatable("message.sbs_core.aether_core"));
			} else if (server.mayInteract(player, pos) && open(server, shape)) {
				stack.consume(1, player);
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static PortalShapeAccess findFrame(Level level, BlockPos clicked, Direction face) {
		// Сначала сторона под прицелом. Клик по лицевой стороне или углу тоже попадает в рамку.
		var first = clicked.relative(face);
		var shape = findAt(level, clicked, first);
		if (shape != null) return shape;
		for (var pos : BlockPos.betweenClosed(clicked.offset(-1, -1, -1), clicked.offset(1, 1, 1))) {
			if (pos.equals(first) || pos.equals(clicked)) continue;
			if (pos.getX() != clicked.getX() && pos.getZ() != clicked.getZ()) continue;
			shape = findAt(level, clicked, pos);
			if (shape != null) return shape;
		}
		return null;
	}

	private static PortalShapeAccess findAt(Level level, BlockPos clicked, BlockPos pos) {
		var state = level.getBlockState(pos);
		if (!state.isAir() && !state.is(Blocks.WATER)) return null;
		return PortalShapeAccess.sbs$findEmpty(level, pos.immutable(), Direction.Axis.X)
				.filter(shape -> glowstoneFrame(level, clicked, shape)).orElse(null);
	}

	private static boolean glowstoneFrame(Level level, BlockPos clicked, PortalShapeAccess shape) {
		// В теге Aether есть и кварц. Проверяем четыре стороны, углы у штатной рамки необязательны.
		var start = shape.sbs$bottomLeft();
		var right = shape.sbs$right();
		int width = shape.sbs$width();
		int height = shape.sbs$height();
		var left = start.relative(right.getOpposite());
		var end = start.relative(right, width);
		if (!BoundingBox.fromCorners(left.below(), end.above(height)).isInside(clicked)) return false;
		for (int x = 0; x < width; x++) {
			var column = start.relative(right, x);
			if (!level.getBlockState(column.below()).is(Blocks.GLOWSTONE)
					|| !level.getBlockState(column.above(height)).is(Blocks.GLOWSTONE)) return false;
		}
		for (int y = 0; y < height; y++) {
			if (!level.getBlockState(left.above(y)).is(Blocks.GLOWSTONE)
					|| !level.getBlockState(end.above(y)).is(Blocks.GLOWSTONE)) return false;
		}
		return true;
	}

	private static boolean open(ServerLevel level, PortalShapeAccess shape) {
		var start = shape.sbs$bottomLeft();
		var end = start.relative(shape.sbs$right(), shape.sbs$width() - 1).above(shape.sbs$height() - 1);
		var portal = BuiltInRegistries.BLOCK.getValue(PORTAL);
		shape.sbs$open(level);
		// createPortalBlocks возвращает void. Берём плату только за полностью заполненный проём.
		for (var pos : BlockPos.betweenClosed(start, end)) {
			if (!level.getBlockState(pos).is(portal)) return false;
		}
		return true;
	}
}

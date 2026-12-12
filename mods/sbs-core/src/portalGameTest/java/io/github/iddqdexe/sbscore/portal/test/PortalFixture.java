package io.github.iddqdexe.sbscore.portal.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

public final class PortalFixture {
	public static Component lastOverlay;
	public static Component lastMessage;
	final ServerLevel level;
	final ServerPlayer player;
	final BlockPos base;
	final Block portal = BuiltInRegistries.BLOCK.get(Identifier.parse("aether_ii:aether_portal")).orElseThrow().value();

	PortalFixture(GameTestHelper h) {
		this(h, 0);
	}

	PortalFixture(GameTestHelper h, int offset) {
		level = h.getLevel();
		player = h.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		base = h.absolutePos(new BlockPos(3, 1, 3)).east(offset);
		player.setPos(Vec3.atCenterOf(base.south(2).above()));
	}

	static ItemStack stack(String id, int count) {
		return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.parse(id)).orElseThrow().value(), count);
	}

	void frame() {
		frame(level, base, Direction.EAST, Blocks.GLOWSTONE);
	}

	static void frame(ServerLevel world, BlockPos sill, Direction along, Block block) {
		for (int x = -1; x <= 2; x++) {
			for (int y = 0; y <= 4; y++) {
				var cell = sill.relative(along, x).above(y);
				boolean edge = x == -1 || x == 2 || y == 0 || y == 4;
				world.setBlockAndUpdate(cell, (edge ? block : Blocks.AIR).defaultBlockState());
			}
		}
	}

	BlockHitResult hit(BlockPos pos, Direction face) {
		return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
	}

	InteractionResult use(ItemStack stack) {
		return use(stack, MAIN_HAND, base, Direction.UP);
	}

	InteractionResult use(ItemStack stack, InteractionHand hand, BlockPos pos, Direction face) {
		player.setItemInHand(hand, stack);
		return player.gameMode.useItemOn(player, level, stack, hand, hit(pos, face));
	}

	boolean open() {
		return level.getBlockState(base.above()).is(portal);
	}
}

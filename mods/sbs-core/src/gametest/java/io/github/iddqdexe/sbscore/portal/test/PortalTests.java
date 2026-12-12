package io.github.iddqdexe.sbscore.portal.test;

import com.aetherteam.aetherii.AetherIIConfig;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import static io.github.iddqdexe.sbscore.portal.test.PortalFixture.stack;

public class PortalTests {
	private static ItemStack cores(int count) {
		return stack("mekanism:teleportation_core", count);
	}

	@GameTest
	public void payOnce(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).prepare(1, 1);
		f.frame();
		var cores = cores(3);
		h.assertTrue(f.use(cores).consumesAction() && f.open(), "Ядро не открыло готовую рамку");
		h.assertTrue(cores.getCount() == 2, "Цена открытия");
		f.use(cores);
		h.assertTrue(f.open() && cores.getCount() == 2, "Повторное списание");
		for (int x = 0; x < 2; x++) {
			for (int y = 1; y <= 3; y++) {
				var cell = f.level.getBlockState(f.base.east(x).above(y));
				h.assertTrue(cell.is(f.portal) && cell.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X,
						"Неверное заполнение проёма");
			}
		}
		h.succeed();
	}

	@GameTest
	public void lastCoreOffHand(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).prepare(1, 1);
		PortalFixture.frame(f.level, f.base, Direction.SOUTH, Blocks.GLOWSTONE);
		var core = cores(1);
		f.use(core, InteractionHand.OFF_HAND, f.base.north().above(), Direction.WEST);
		h.assertTrue(f.open() && core.isEmpty(), "Клик сбоку по рамке Z, последнее ядро во второй руке");
		h.succeed();
	}

	@GameTest
	public void creative(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).prepare(1, 1);
		f.frame();
		f.player.setGameMode(GameType.CREATIVE);
		var core = cores(1);
		f.use(core);
		h.assertTrue(f.open() && core.getCount() == 1, "В творческом режиме открытие бесплатно");
		h.succeed();
	}

	@GameTest
	public void invalidFrames(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).prepare(1, 1);
		var core = cores(1);
		f.level.setBlockAndUpdate(f.base, Blocks.GLOWSTONE.defaultBlockState());
		f.use(core);
		h.assertTrue(!f.open() && core.getCount() == 1, "Одиночный блок");
		f.frame();
		f.level.setBlockAndUpdate(f.base.above(4), Blocks.AIR.defaultBlockState());
		f.use(core);
		h.assertTrue(!f.open() && core.getCount() == 1, "Нет верхнего блока");
		f.level.setBlockAndUpdate(f.base.above(4), Blocks.QUARTZ_BLOCK.defaultBlockState());
		f.use(core);
		h.assertTrue(!f.open() && core.getCount() == 1, "Подмена светокамня кварцем");
		f.frame();
		f.level.setBlockAndUpdate(f.base.east().above(3), Blocks.STONE.defaultBlockState());
		f.use(core);
		h.assertTrue(!f.open() && core.getCount() == 1, "Занятый проём");
		h.succeed();
	}

	@GameTest
	public void blockUpdate(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).prepare(1, 1);
		f.frame();
		f.level.setBlockAndUpdate(f.base.above(), Blocks.WATER.defaultBlockState());
		h.assertTrue(f.level.getBlockState(f.base.above()).is(Blocks.WATER), "Источник воды открыл портал");
		var core = cores(1);
		f.use(core);
		h.assertTrue(f.open() && core.isEmpty(), "Вода помешала открытию ядром");
		h.succeed();
	}

	@GameTest
	public void waterClick(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).clear();
		var water = new ItemStack(Items.WATER_BUCKET);
		f.level.setBlockAndUpdate(f.base, Blocks.GLOWSTONE.defaultBlockState());
		h.assertTrue(!f.use(water).consumesAction(), "Заблокировано ведро вне рамки");
		f.frame();
		for (var bucket : new ItemStack[] { water, stack("aether_ii:skyroot_water_bucket", 1) }) {
			PortalFixture.lastOverlay = null;
			h.assertTrue(f.use(bucket).consumesAction(), "Нет ответа на попытку открыть водой");
			var lastOverlay = PortalFixture.lastOverlay;
			h.assertTrue(lastOverlay != null && lastOverlay.getContents() instanceof TranslatableContents text
					&& text.getKey().equals("message.sbs_core.aether_core"), "Не показана подсказка о ядре");
			h.assertTrue(!f.open() && bucket.getCount() == 1 && f.level.isEmptyBlock(f.base.above()), "Ведро потрачено");
		}
		h.succeed();
	}

	@GameTest
	public void otherActivator(GameTestHelper h) {
		var f = new PortalFixture(h);
		f.frame();
		var stick = new ItemStack(Items.STICK);
		h.assertTrue(stick.is(AetherIITags.Items.AETHER_PORTAL_ACTIVATION_ITEMS), "Не загружен тестовый тег");
		f.use(stick);
		h.assertTrue(!f.open(), "Предмет из тега активаторов открыл портал без ядра");
		h.succeed();
	}

	@GameTest
	public void loginBypass(GameTestHelper h) {
		var f = new PortalFixture(h);
		var config = AetherIIConfig.COMMON.spawn_in_aether;
		boolean previous = config.get();
		try {
			config.set(true);
			var attachment = f.player.getAttachedOrCreate(AetherIIDataAttachments.PLAYER);
			attachment.setCanSpawnInAether(true);
			attachment.login(f.player);
			h.assertTrue(f.player.level() == f.level, "Старт на островах в обход портала");
		} finally {
			config.set(previous);
		}
		h.succeed();
	}

	@GameTest
	public void readyMadeFrame(GameTestHelper h) {
		var f = new PortalFixture(h);
		f.level.setBlockAndUpdate(f.base, Blocks.STONE.defaultBlockState());
		var item = stack("aether_ii:aether_portal_frame", 1);
		f.use(item);
		h.assertTrue(item.getCount() == 1 && f.level.isEmptyBlock(f.base.above()), "Готовая рамка обходит оплату");
		h.succeed();
	}

	@GameTest
	public void freeReturn(GameTestHelper h) {
		var f = new PortalFixture(h);
		new TechScores(f.player).clear();
		var isles = f.level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
				Identifier.parse("aether_ii:aether_holy_isles")));
		h.assertTrue(isles != null, "Нет измерения Holy Isles");
		var pos = new BlockPos(520, 200, 520);
		PortalFixture.frame(isles, pos, Direction.EAST, Blocks.GLOWSTONE);
		isles.setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
		h.assertTrue(isles.getBlockState(pos.above()).is(f.portal), "Вода на островах должна открывать портал");
		isles.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		h.assertTrue(!isles.getBlockState(pos.above()).is(f.portal), "Разрушение выхода на островах");
		isles.setBlockAndUpdate(pos, Blocks.GLOWSTONE.defaultBlockState());
		isles.setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
		h.assertTrue(isles.getBlockState(pos.above()).is(f.portal), "Восстановление выхода водой");
		h.succeed();
	}

	@GameTest
	public void replaceDestroyedExit(GameTestHelper h) {
		// В радиус поиска (128 блоков) не должны попасть порталы из соседних тестов.
		var f = new PortalFixture(h, 400);
		var scores = new TechScores(f.player);
		scores.prepare(1, 1);
		f.frame();
		f.use(cores(1));
		h.assertTrue(f.open(), "Нет портала для перехода");
		scores.clear();
		var portal = (Portal) f.portal;
		var inside = f.base.above();
		var visitor = h.makeMockServerPlayerInLevel();
		visitor.setGameMode(GameType.SURVIVAL);
		visitor.setPos(Vec3.atBottomCenterOf(inside));
		var there = portal.getPortalDestination(f.level, visitor, inside);
		h.assertTrue(there != null && there.newLevel().dimension().identifier().toString().equals("aether_ii:aether_holy_isles"),
				"Нет перехода на острова");
		visitor.teleport(there);
		var isles = there.newLevel();
		var exit = visitor.blockPosition();
		h.assertTrue(visitor.level() == isles && isles.getBlockState(exit).is(f.portal), "Нет встречного портала");
		f.level.setBlockAndUpdate(f.base, Blocks.AIR.defaultBlockState());
		h.assertTrue(!f.open(), "Сломанная рамка осталась активной");
		var back = portal.getPortalDestination(isles, visitor, exit);
		h.assertTrue(back != null && back.newLevel() == f.level, "Нет пути домой");
		visitor.teleport(back);
		h.assertTrue(visitor.level() == f.level && f.level.getBlockState(visitor.blockPosition()).is(f.portal),
				"Выход после разрушения не восстановился");
		h.succeed();
	}
}

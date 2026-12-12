package com.aetherteam.aetherii.gametest;

import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.aetherteam.aetherii.block.construction.AetherFarmlandBlock;
import com.aetherteam.aetherii.block.natural.OrangeTreeBlock;
import com.aetherteam.aetherii.blockentity.IcestoneBlockEntity;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.item.AetherIIItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

import static com.aetherteam.aetherii.block.AetherIIBlocks.*;

public class TerrainGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);

    @GameTest
    public void coveredSoil(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        world.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (var block : new net.minecraft.world.level.block.Block[]{AETHER_DIRT_PATH, AETHER_FARMLAND}) {
            world.removeBlock(pos, false);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.below(), false);
            var ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, block.asItem().getDefaultInstance(), hit);
            h.assertTrue(block.getStateForPlacement(ctx).is(AETHER_DIRT), "Установка под камнем " + block);
            var state = block.defaultBlockState();
            world.setBlock(pos, state, 2);
            state.tick(world, pos, world.getRandom());
            h.assertBlockPresent(AETHER_DIRT, CENTER);
        }
        h.succeed();
    }

    @GameTest
    public void moistureAndTrampling(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        var farm = (AetherFarmlandBlock) AETHER_FARMLAND;
        var dry = farm.defaultBlockState();
        world.setBlockAndUpdate(pos, dry);
        h.assertTrue(!farm.isFertile(dry, world, pos), "Сухая пашня");
        world.setBlockAndUpdate(pos.east(2), Blocks.WATER.defaultBlockState());
        dry.randomTick(world, pos, world.getRandom());
        var wet = world.getBlockState(pos);
        h.assertTrue(wet.getValue(FarmlandBlock.MOISTURE) == 7 && farm.isFertile(wet, world, pos), "Увлажнение");
        world.setBlockAndUpdate(pos.east(2), Blocks.AIR.defaultBlockState());
        wet.randomTick(world, pos, world.getRandom());
        h.assertTrue(world.getBlockState(pos).getValue(FarmlandBlock.MOISTURE) == 6, "Высыхание");
        world.setBlockAndUpdate(pos, dry);
        dry.randomTick(world, pos, world.getRandom());
        h.assertBlockPresent(AETHER_DIRT, CENTER);
        world.setBlockAndUpdate(pos, wet);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        farm.fallOn(world, wet, pos, player, 0.25);
        h.assertBlockPresent(farm, CENTER);
        farm.fallOn(world, wet, pos, player, 2.0);
        h.assertBlockPresent(AETHER_DIRT, CENTER);
        h.succeed();
    }

    @GameTest
    public void freezingParts(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        for (var part : new net.minecraft.world.level.block.Block[]{ICESTONE_SLAB, ICESTONE_WALL, ICESTONE_STAIRS}) {
            var state = part.defaultBlockState();
            world.setBlockAndUpdate(pos, state);
            var ice = (IcestoneBlockEntity) world.getBlockEntity(pos);
            h.assertTrue(((EntityBlock) part).getListener(world, ice) == ice.getListener(), "Слушатель " + part);
            h.assertTrue(state.getMenuProvider(world, pos) == null && state.getTicker(world, ice.getType()) == null, "Меню или тикер");
            h.assertTrue(!state.triggerEvent(world, pos, 23, 1), "Неизвестное событие");
        }
        h.succeed();
    }

    @GameTest
    public void thawAndCascade(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        var age = BlockStateProperties.AGE_3;
        var ice = FROSTED_ICE.defaultBlockState();
        world.setBlock(pos, ice.setValue(age, 3), 2);
        // Плотный край выдерживает обновление соседа при таянии центра.
        for (var p : BlockPos.betweenClosed(pos.east().north(), pos.east(2).south())) world.setBlock(p, ice, 2);
        world.getBlockState(pos).tick(world, pos, world.getRandom());
        h.assertBlockPresent(Blocks.WATER, CENTER);
        h.assertTrue(world.getBlockState(pos.east()).getValue(age) == 1, "Не состарился сосед");
        h.assertTrue(world.getBlockState(pos.east(2)).getValue(age) == 0, "Лишний каскад");
        pos = pos.west(2);
        var obsidian = UNSTABLE_OBSIDIAN.defaultBlockState();
        world.setBlock(pos, obsidian, 2);
        obsidian.randomTick(world, pos, world.getRandom());
        h.assertTrue(world.getBlockState(pos).getValue(age) == 1, "Случайный тик");
        h.assertTrue(world.getBlockTicks().hasScheduledTick(pos, UNSTABLE_OBSIDIAN), "Нет повторного тика");
        world.neighborChanged(pos, UNSTABLE_OBSIDIAN, null);
        h.assertTrue(world.getBlockState(pos).is(Blocks.LAVA), "Распад без опоры");
        h.succeed();
    }

    @GameTest
    public void aercloudSurfaces(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(CENTER);
        var cloud = COLD_AERCLOUD.defaultBlockState();
        var empty = CollisionContext.empty();
        var y = Direction.Axis.Y;
        h.assertTrue(!cloud.propagatesSkylightDown() && cloud.getShadeBrightness(level, pos) == 0.25f, "Свет");
        h.assertTrue(cloud.getVisualShape(level, pos, empty).isEmpty(), "Обзор");
        var item = new ItemEntity(level, 0, 0, 0, Items.STICK.getDefaultInstance());
        h.assertTrue(cloud.getCollisionShape(level, pos, CollisionContext.of(item)).max(y) == 0.65, "Предмет");
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.fallDistance = 2.5;
        h.assertTrue(cloud.getCollisionShape(level, pos, CollisionContext.of(player)).max(y) < 0.01, "Опора");
        player.fallDistance = 3;
        h.assertTrue(cloud.getCollisionShape(level, pos, CollisionContext.of(player)).max(y) == 0.9, "Падение");
        var skiff = AetherIIEntityTypes.CLOUD_SKIFF.create(level, EntitySpawnReason.COMMAND);
        skiff.setPos(Vec3.atCenterOf(pos));
        h.assertTrue(cloud.getCollisionShape(level, pos, CollisionContext.of(skiff)).isEmpty(), "Лодка внутри");
        skiff.setPos(Vec3.atCenterOf(pos.above()));
        h.assertTrue(cloud.getCollisionShape(level, pos, CollisionContext.of(skiff)).max(y) == 1, "Лодка сверху");
        level.setBlockAndUpdate(pos.above(), cloud);
        h.assertTrue(cloud.getCollisionShape(level, pos, CollisionContext.of(item)).max(y) == 1, "Стопка");
        h.succeed();
    }

    @GameTest
    public void orangeHarvest(GameTestHelper h) {
        harvest(h, GameType.SURVIVAL, true);
    }

    @GameTest
    public void orangeTrunk(GameTestHelper h) {
        harvest(h, GameType.SURVIVAL, false);
    }

    @GameTest
    public void orangeCreativeTop(GameTestHelper h) {
        harvest(h, GameType.CREATIVE, true);
    }

    @GameTest
    public void orangeCreativeBottom(GameTestHelper h) {
        harvest(h, GameType.CREATIVE, false);
    }

    private static void harvest(GameTestHelper h, GameType mode, boolean upper) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        var tree = (OrangeTreeBlock) ORANGE_TREE;
        world.setBlockAndUpdate(pos.below(), AETHER_DIRT.defaultBlockState());
        world.setBlockAndUpdate(pos, tree.defaultBlockState());
        for (int i = 1; i <= 4; i++) {
            tree.performBonemeal(world, world.getRandom(), pos, world.getBlockState(pos), BonemealSource.INTERACTION);
            h.assertTrue(world.getBlockState(pos).getValue(OrangeTreeBlock.AGE) == i, "Рост " + i);
        }
        var top = pos.above();
        var fruit = world.getBlockState(top);
        h.assertTrue(OrangeTreeBlock.keepsBlockOnBreak(fruit) && fruit.canSurvive(world, top), "Крона");
        h.assertTrue(fruit.getSeed(top) == world.getBlockState(pos).getSeed(pos), "Разные варианты модели");
        var player = TestPlayers.inMode(h, mode);
        // При возрасте 4 незачарованная лопатка даёт ровно один плод из таблицы оригинала.
        player.setItemInHand(InteractionHand.MAIN_HAND, AetherIIItems.ZANITE_TROWEL.getDefaultInstance());
        var expected = Block.getDrops(world.getBlockState(pos), world, top,
                null, player, player.getMainHandItem());
        h.assertTrue(expected.size() == 1 && expected.getFirst().is(AetherIIItems.ORANGE)
                && expected.getFirst().getCount() == 1, "Таблица не выдала плод " + expected);
        boolean broken = player.gameMode.destroyBlock(upper ? top : pos);
        var drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
        String result = "Разрушение=" + broken + ", добыча=" + drops + ", дерево="
                + world.getBlockState(pos) + ", " + world.getBlockState(top);
        if (mode == GameType.SURVIVAL) {
            h.assertTrue(broken && drops.size() == 1 && drops.getFirst().getItem().is(AetherIIItems.ORANGE)
                    && drops.getFirst().getItem().getCount() == 1, result);
            var bare = tree.defaultBlockState().setValue(OrangeTreeBlock.AGE, 3);
            h.assertTrue(world.getBlockState(pos) == bare && world.getBlockState(top)
                    == bare.setValue(OrangeTreeBlock.HALF, DoubleBlockHalf.UPPER), result);
        } else {
            h.assertTrue(broken && drops.isEmpty() && world.isEmptyBlock(pos) && world.isEmptyBlock(top), result);
        }
        h.succeed();
    }
}

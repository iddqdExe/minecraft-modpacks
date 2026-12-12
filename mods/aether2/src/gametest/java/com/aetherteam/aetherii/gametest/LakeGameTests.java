package com.aetherteam.aetherii.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.world.feature.AetherLakeFeature;
import com.aetherteam.aetherii.world.feature.configuration.AetherLakeConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public class LakeGameTests {
    private static final BlockPos SURFACE = new BlockPos(0, 4, 0);

    // Объём 16×8×16 больше пустой структуры. Грунт и записи изолированы от соседних тестов.
    private static WorldGenLevel terrain(GameTestHelper h, Map<BlockPos, BlockState> writes, BlockState ground) {
        return (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getMinY" -> -64;
                    case "getBlockState" -> {
                        var pos = (BlockPos) args[0];
                        yield writes.getOrDefault(pos, pos.getY() < 4 ? ground : Blocks.AIR.defaultBlockState());
                    }
                    case "setBlock" -> {
                        writes.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                        yield true;
                    }
                    case "scheduleTick" -> null;
                    case "getBiome" -> h.getLevel().getBiome(h.absolutePos(BlockPos.ZERO));
                    default -> method.invoke(h.getLevel(), args);
                });
    }

    @GameTest
    public void pondShapeAndLeaks(GameTestHelper h) {
        var pond = new AetherLakeFeature(new AetherLakeConfiguration(ConstantInt.of(2),
                BlockStateProvider.of(Blocks.WATER), BlockStateProvider.of(AetherIIBlocks.COARSE_AETHER_DIRT)));
        var changes = new HashMap<BlockPos, BlockState>();
        var air = terrain(h, changes, Blocks.AIR.defaultBlockState());
        var generator = h.getLevel().getChunkSource().getGenerator();
        h.assertTrue(!pond.place(air, generator, RandomSource.create(73), SURFACE) && changes.isEmpty(), "Утечка");
        var soil = terrain(h, changes, AetherIIBlocks.AETHER_DIRT.defaultBlockState());
        h.assertTrue(!pond.place(soil, generator, RandomSource.create(73), SURFACE.below(64)), "Нижняя граница");
        var rng = RandomSource.create(73);
        h.assertTrue(pond.place(soil, generator, rng, SURFACE), "Озеро не создалось");
        int checksum = 1;
        for (var p : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(15, 7, 15))) {
            var state = changes.get(p);
            int kind = state == null ? 0 : state.is(Blocks.WATER) ? 1 : state.is(Blocks.CAVE_AIR) ? 2 :
                    state.is(AetherIIBlocks.COARSE_AETHER_DIRT) ? 3 : 4;
            checksum = 31 * checksum + kind;
        }
        int next = rng.nextInt();
        h.assertTrue(checksum == 2037312904 && next == 373939922, "Контур и состояние генератора " + checksum + " " + next);
        h.succeed();
    }
}

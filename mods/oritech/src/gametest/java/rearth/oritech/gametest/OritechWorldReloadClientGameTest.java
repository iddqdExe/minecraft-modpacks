package rearth.oritech.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import rearth.oritech.block.entity.processing.PulverizerBlockEntity;
import rearth.oritech.init.BlockContent;

/**
 * C2 финального ревью: мир с машинами Oritech снова открывается. Загрузка чанка с машиной вызывает событие
 * загрузки блок-сущности посреди загрузки чанка; чтение соседей оттуда вешало сервер.
 */
@SuppressWarnings("UnstableApiUsage")
public class OritechWorldReloadClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        TestWorldSave save;
        BlockPos pulverizer;
        try (var singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            pulverizer = singleplayer.getServer().computeOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var pos = player.blockPosition().offset(2, 0, 2);
                player.level().setBlockAndUpdate(pos, BlockContent.PULVERIZER.get().defaultBlockState());
                player.level().setBlockAndUpdate(pos.east(), BlockContent.BASIC_GENERATOR.get().defaultBlockState());
                return pos;
            });
            context.waitTicks(20);
            save = singleplayer.getWorldSave();
        }

        try (var reopened = save.open()) {
            reopened.getConnection().waitForChunksRender();
            boolean present = reopened.getServer().computeOnServer(server ->
                    server.overworld().getBlockEntity(pulverizer) instanceof PulverizerBlockEntity);
            if (!present) {
                throw new AssertionError("pulverizer is back after reopening the world at " + pulverizer);
            }
        }
    }
}

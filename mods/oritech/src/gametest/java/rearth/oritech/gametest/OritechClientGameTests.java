package rearth.oritech.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import rearth.oritech.client.ui.UpgradableOritechScreen;
import rearth.oritech.init.BlockContent;

/**
 * Клиентский GameTest: мир с машинами Oritech и экран пульверизатора. Проверяет, что клиент 26.3 грузит модели
 * GeckoLib, рендереры блок-сущностей (жидкость в баке), CTM Athena и экраны; скриншоты смотрим глазами.
 */
@SuppressWarnings("UnstableApiUsage")
public class OritechClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            BlockPos pulverizer = singleplayer.getServer().computeOnServer(OritechClientGameTests::buildShowcase);
            context.waitTicks(60);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("oritech-machines");

            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.level().getBlockState(pulverizer).useWithoutItem(player.level(), player,
                        new BlockHitResult(Vec3.atCenterOf(pulverizer), Direction.UP, pulverizer, false));
            });
            context.waitForScreen(UpgradableOritechScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("oritech-pulverizer-gui");
            context.setScreen(() -> null);
        }
    }

    /** Ряд машин в пяти блоках перед игроком (игрок в тестовом мире смотрит на юг, +Z). */
    private static BlockPos buildShowcase(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        var base = player.blockPosition().offset(-3, 0, 5);
        BlockPos[] row = new BlockPos[7];
        for (int i = 0; i < row.length; i++) {
            row[i] = base.offset(i, 0, 0);
        }
        level.setBlockAndUpdate(row[0], BlockContent.BASIC_GENERATOR.get().defaultBlockState());
        level.setBlockAndUpdate(row[1], BlockContent.PULVERIZER.get().defaultBlockState());
        level.setBlockAndUpdate(row[2], BlockContent.MACHINE_FRAME.get().defaultBlockState());
        level.setBlockAndUpdate(row[3], BlockContent.PORTABLE_TANK.get().defaultBlockState());
        // CTM Athena: несколько плит покрытия подряд должны соединиться
        level.setBlockAndUpdate(row[4], BlockContent.CARBON_PLATING_SLAB.get().defaultBlockState());
        level.setBlockAndUpdate(row[5], BlockContent.NICKEL_ORE.get().defaultBlockState());
        level.setBlockAndUpdate(row[6], BlockContent.BIOMASS.get().defaultBlockState());

        var tank = FluidStorage.SIDED.find(level, row[3], Direction.UP);
        if (tank != null) {
            try (var tx = Transaction.openOuter()) {
                tank.insert(FluidVariant.of(Fluids.WATER), 4 * FluidConstants.BUCKET, tx);
                tx.commit();
            }
        }
        return row[1];
    }
}

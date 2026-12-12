package owmii.powah.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import owmii.powah.block.Blcks;
import owmii.powah.block.Tier;
import owmii.powah.block.magmator.MagmatorBlockEntity;

/**
 * Клиентский GameTest: мир с машинами Powah и скриншот. Проверяет, что модели, BlockEntity-рендереры
 * (кабель, бак магматора) и пайплайны работают в Fabric-клиенте; скриншот смотрим глазами.
 */
@SuppressWarnings("UnstableApiUsage")
public class PowahClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            singleplayer.getServer().runOnServer(PowahClientGameTests::buildShowcase);
            context.waitTicks(60);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("powah-machines");
        }
    }

    /** Ряд машин в пяти блоках перед игроком (игрок в тестовом мире смотрит на юг, +Z). */
    private static void buildShowcase(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        var base = player.blockPosition().offset(-3, 0, 5);
        BlockPos[] row = new BlockPos[7];
        for (int i = 0; i < row.length; i++) {
            row[i] = base.offset(i, 0, 0);
        }
        level.setBlockAndUpdate(row[0], Blcks.ENERGY_CELL.get(Tier.BLAZING).defaultBlockState());
        level.setBlockAndUpdate(row[1], Blcks.ENERGY_CABLE.get(Tier.BLAZING).defaultBlockState());
        level.setBlockAndUpdate(row[2], Blcks.FURNATOR.get(Tier.BASIC).defaultBlockState());
        level.setBlockAndUpdate(row[3], Blcks.MAGMATOR.get(Tier.BASIC).defaultBlockState());
        level.setBlockAndUpdate(row[4].below(), Blocks.MAGMA_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(row[4], Blcks.THERMO_GENERATOR.get(Tier.BASIC).defaultBlockState());
        level.setBlockAndUpdate(row[5], Blcks.SOLAR_PANEL.get(Tier.BASIC).defaultBlockState());
        level.setBlockAndUpdate(row[6], Blcks.ENERGIZING_ORB.get().defaultBlockState());

        if (level.getBlockEntity(row[3]) instanceof MagmatorBlockEntity magmator) {
            try (var tx = Transaction.openOuter()) {
                magmator.getTank().insert(FluidVariant.of(Fluids.LAVA), 4000, tx);
                tx.commit();
            }
        }

    }
}

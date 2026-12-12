package mekanism.port.tests;

import java.util.List;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.render.MekanismRenderPipelines;
import mekanism.common.Mekanism;
import mekanism.common.tile.base.TileEntityMekanism;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class MachineScreensTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        checkPipelines(MekanismRenderPipelines.OIT_ARMOR_TRANSLUCENT_GLINT, "mekanism_armor_translucent_glint");
        checkPipelines(MekanismRenderPipelines.OIT_SPS, "mekanism_sps");
        try (var server = context.worldBuilder().createServer(); var connection = server.connect()) {
            connection.waitForChunksDownload();
            try (var checks = MachineMenuChecks.prepare(context, server, connection)) {
                checks.check(false);
                // Проверяем модели и меню на том же соединении после смены рецептов.
                LateRecipe.check(context, server, connection);
                checks.check(true);
            }
            // Убрать всплывающие подсказки Minecraft перед снимками.
            context.runOnClient(client -> client.gui.toastManager().clear());
            var origin = server.computeOnServer(s -> connection.getServerPlayer().blockPosition());
            int index = 0;
            for (String id : List.of("basic_energy_cube", "basic_fluid_tank", "basic_chemical_tank", "logistical_sorter",
                    "electric_pump", "electrolytic_separator", "purification_chamber", "crusher", "enrichment_chamber",
                    "energized_smelter", "basic_smelting_factory")) {
                var pos = origin.offset(index % 4 - 2, 0, index / 4 + 2);
                index++;
                var block = BuiltInRegistries.BLOCK.getOptional(Mekanism.rl(id)).orElseThrow();
                server.runOnServer(s -> connection.getServerLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
                context.waitFor(client -> client.level.getBlockState(pos).is(block));
                server.runOnServer(s -> {
                    var level = connection.getServerLevel();
                    var machine = (TileEntityMekanism) level.getBlockEntity(pos);
                    if (!machine.openGui(level, connection.getServerPlayer()).consumesAction()) throw new AssertionError(id);
                });
                context.waitForScreen(GuiMekanismTile.class);
                context.waitTicks(3);
                context.runOnClient(client -> {
                    if (!(client.gui.screen() instanceof GuiMekanismTile<?, ?> gui)
                            || gui.getMenu() != client.player.containerMenu
                            || gui.getMenu().getTileEntity() != client.level.getBlockEntity(pos)) throw new AssertionError(id);
                    var models = client.getModelManager().getBlockStateModelSet();
                    if (models.get(client.level.getBlockState(pos)) == models.missingModel()) {
                        throw new AssertionError("Нет модели блока после /reload: " + id);
                    }
                    Mekanism.logger.info("Открыт экран {} для {}", gui.getClass().getSimpleName(), id);
                });
                context.takeScreenshot(id);
                context.runOnClient(client -> client.player.closeContainer());
                connection.waitForServerboundPackets();
            }
        }
    }

    private static void checkPipelines(OitPipelineSet set, String name) {
        var ids = List.of(set.depthBoundsPipeline().getLocation(), set.transmittancePipeline().getLocation(),
                set.accumulatePipeline().getLocation());
        for (String stage : List.of("depth_bounds", "transmittance", "accumulate")) {
            if (!ids.contains(Identifier.withDefaultNamespace("pipeline/oit_" + stage + "_" + name))) {
                throw new AssertionError(ids);
            }
        }
    }
}

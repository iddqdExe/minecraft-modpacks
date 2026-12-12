package mekanism.generators.gametest;

import java.util.List;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import mekanism.generators.client.gui.GuiFissionReactor;
import mekanism.generators.client.gui.GuiFusionReactorController;
import mekanism.generators.client.gui.GuiIndustrialTurbine;
import mekanism.generators.client.gui.GuiBioGenerator;
import mekanism.generators.client.gui.GuiGasGenerator;
import mekanism.generators.client.gui.GuiHeatGenerator;
import mekanism.generators.client.gui.GuiSolarGenerator;
import mekanism.generators.client.gui.GuiWindGenerator;
import mekanism.generators.client.model.GeneratorsModelCache;
import mekanism.generators.common.registries.GeneratorsBlocks;
import mekanism.generators.common.registries.GeneratorsBuilders;
import mekanism.generators.common.registries.GeneratorsFluids;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.tile.TileEntityGenerator;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

@SuppressWarnings("UnstableApiUsage")
public class GeneratorsClientTest implements FabricClientGameTest {
    private static final List<Class<? extends Screen>> SCREENS = List.of(GuiWindGenerator.class, GuiBioGenerator.class,
          GuiSolarGenerator.class, GuiGasGenerator.class, GuiHeatGenerator.class, GuiSolarGenerator.class);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksRender();
            var origin = server.computeOnServer(GeneratorsClientTest::place);
            context.waitTicks(45);
            world.getConnection().waitForChunksRender();
            context.runOnClient(client -> {
                client.gui.hud.getChat().clearMessages(false);
                client.player.setXRot(-12);
                for (var fluid : GeneratorsFluids.FLUIDS.getEntries()) {
                    var model = client.getModelManager().getFluidStateModelSet().get(fluid.get().defaultFluidState());
                    var expected = fluid.getFluidType();
                    if (model.tintSource() == null || model.tintSource().color(fluid.getBlock().defaultBlockState()) != expected.color ||
                          !model.stillMaterial().sprite().contents().name().equals(expected.stillTexture)) {
                        throw new AssertionError("Не загружена жидкость " + fluid.getId());
                    }
                }
            });
            context.waitTicks(4);
            context.takeScreenshot("generators");
            context.runOnClient(client -> {
                var parts = GeneratorsModelCache.INSTANCE.WIND_GENERATOR_BLADES.getBakedModel();
                if (parts.stream().mapToInt(p -> p.getQuads(null).size()).sum() != 41) throw new AssertionError("Нет лопастей");
            });
            for (int i = 0; i < SCREENS.size(); i++) {
                var pos = origin.east(i);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var tile = (TileEntityGenerator) player.level().getBlockEntity(pos);
                    if (tile instanceof TileEntityBioGenerator && tile.energyContainer().isEmpty()) throw new AssertionError("Нет выработки");
                    tile.openGui(player.level(), player);
                });
                checkScreen(context, SCREENS.get(i), "generator-" + i);
            }
            var structures = server.computeOnServer(GeneratorsClientTest::placeStructures);
            context.waitTicks(60);
            world.getConnection().waitForChunksRender();
            var menus = List.of(GuiIndustrialTurbine.class, GuiFusionReactorController.class, GuiFissionReactor.class);
            for (int i = 0; i < menus.size(); i++) {
                var pos = structures.get(i);
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var tile = (TileEntityMultiblock<?>) player.level().getBlockEntity(pos);
                    if (!tile.getMultiblock().isFormed()) throw new AssertionError("Не собрана структура " + pos);
                    tile.openGui(player.level(), player);
                });
                checkScreen(context, menus.get(i), "structure-" + i);
            }
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.connection.teleport(player.getX(), player.getY(), player.getZ() + 4.5, 180, -6);
            });
            context.waitTicks(10);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("structures");
            System.out.println("Generators Fabric — проверены жидкости, лопасти и 9 экранов");
        }
    }

    private static void checkScreen(ClientGameTestContext context, Class<? extends Screen> screen, String name) {
        context.waitForScreen(screen);
        context.waitTicks(6);
        context.takeScreenshot(name);
        context.runOnClient(client -> client.player.closeContainer());
        context.waitFor(client -> client.gui.screen() == null);
    }

    private static List<BlockPos> placeStructures(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        var turbine = player.blockPosition().offset(-7, 0, -6);
        var fusion = turbine.east(6);
        var fission = fusion.east(6);
        new GeneratorsBuilders.TurbineBuilder(5, 5) {
            void place() {
                build(level, turbine, false);
            }
        }.place();
        new GeneratorsBuilders.FusionReactorBuilder() {
            void place() {
                build(level, fusion, false);
            }
        }.place();
        for (var pos : BlockPos.betweenClosed(fission, fission.offset(2, 3, 2))) {
            level.setBlockAndUpdate(pos, GeneratorsBlocks.FISSION_REACTOR_CASING.get().defaultBlockState());
        }
        level.setBlockAndUpdate(fission.offset(1, 1, 1), GeneratorsBlocks.FISSION_FUEL_ASSEMBLY.get().defaultBlockState());
        level.setBlockAndUpdate(fission.offset(1, 2, 1), GeneratorsBlocks.CONTROL_ROD_ASSEMBLY.get().defaultBlockState());
        return List.of(turbine.offset(4, 0, 4), fusion.offset(2, 4, 2), fission.south(2));
    }

    private static BlockPos place(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        int slot = 1;
        for (var fluid : GeneratorsFluids.FLUIDS.getEntries()) {
            player.getInventory().setItem(slot++, new ItemStack(fluid.getBucket().get()));
        }
        player.getInventory().setItem(slot, new ItemStack(GeneratorsBlocks.WIND_GENERATOR));
        var origin = player.blockPosition().offset(-3, 0, 6);
        var blocks = List.of(GeneratorsBlocks.WIND_GENERATOR.get(), GeneratorsBlocks.BIO_GENERATOR.get(),
              GeneratorsBlocks.SOLAR_GENERATOR.get(), GeneratorsBlocks.GAS_BURNING_GENERATOR.get(),
              GeneratorsBlocks.HEAT_GENERATOR.get(), GeneratorsBlocks.ADVANCED_SOLAR_GENERATOR.get());
        for (int i = 0; i < blocks.size(); i++) {
            var block = blocks.get(i);
            var pos = origin.east(i);
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            var stack = new ItemStack(block);
            var tile = (TileEntityGenerator) level.getBlockEntity(pos);
            tile.applyComponentsFromItemStack(stack);
            block.setPlacedBy(level, pos, tile.getBlockState(), player, stack);
            if (tile instanceof TileEntityBioGenerator bio) {
                bio.getInventorySlots().getFirst().setContents(ItemResource.of(new ItemStack(MekanismItems.BIO_FUEL.get())), 4, null);
            }
        }
        return origin;
    }
}

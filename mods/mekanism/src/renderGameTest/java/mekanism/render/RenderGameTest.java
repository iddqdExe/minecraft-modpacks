package mekanism.render;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.transmitter.TileEntityMechanicalPipe;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import mekanism.port.neo.client.model.DynamicBlockStateModel;
import mekanism.port.neo.transfer.fluid.FluidResource;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;

@SuppressWarnings("UnstableApiUsage")
public final class RenderGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksRender();
            var center = server.computeOnServer(RenderGameTest::place);
            context.waitTicks(35);
            world.getConnection().waitForChunksRender();
            context.runOnClient(client -> {
                client.gui.hud.getChat().clearMessages(false);
                client.player.setYRot(0);
                client.player.setXRot(1);
            });
            context.waitTicks(6);
            context.takeScreenshot("empty");
            context.runOnClient(client -> checkModels(client, center));
            server.runOnServer(s -> fill(s.overworld(), center));
            context.waitTicks(45);
            context.takeScreenshot("full");
            context.runOnClient(client -> checkContents(client.level, center));
            server.runOnServer(s -> s.overworld().removeBlock(center, false));
            context.waitTicks(15);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("split");
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(center, MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState()));
            context.waitTicks(30);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("joined");
            context.runOnClient(client -> checkModels(client, center));
            var previous = context.computeOnClient(client -> client.getModelManager().getBlockStateModelSet().get(client.level.getBlockState(center)));
            var reload = context.computeOnClient(Minecraft::reloadResourcePacks);
            context.waitFor(client -> reload.isDone(), 1200);
            reload.join();
            context.waitTicks(20);
            world.getConnection().waitForChunksRender();
            context.runOnClient(client -> {
                if (previous == client.getModelManager().getBlockStateModelSet().get(client.level.getBlockState(center))) {
                    throw new AssertionError("Старая модель после смены ресурсов");
                }
                checkModels(client, center);
                checkContents(client.level, center);
            });
            context.takeScreenshot("reload");
        }
    }

    private static BlockPos place(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        var center = player.blockPosition().offset(0, 1, 5);
        var rows = List.of(MekanismBlocks.BASIC_UNIVERSAL_CABLE.get(), MekanismBlocks.BASIC_MECHANICAL_PIPE.get(),
              MekanismBlocks.BASIC_PRESSURIZED_TUBE.get(), MekanismBlocks.BASIC_LOGISTICAL_TRANSPORTER.get());
        for (int i = 0; i < rows.size(); i++) {
            var block = rows.get(i);
            player.getInventory().setItem(i + 1, new ItemStack(block));
            for (int x = -3; x <= 3; x++) level.setBlockAndUpdate(center.offset(x, i - 1, 0), block.defaultBlockState());
        }
        level.setBlockAndUpdate(center.east(3).north(), MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState());
        level.setBlockAndUpdate(center.west(2).north(), MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState());
        return center;
    }

    private static void fill(Level level, BlockPos center) {
        var energy = ((TileEntityUniversalCable) level.getBlockEntity(center.below())).getTransmitter().getTransmitterNetworkNN();
        var water = ((TileEntityMechanicalPipe) level.getBlockEntity(center)).getTransmitter().getTransmitterNetworkNN();
        var gas = ((TileEntityPressurizedTube) level.getBlockEntity(center.above())).getTransmitter().getTransmitterNetworkNN();
        energy.energyContainer.setEnergy(energy.getCapacity(), null);
        water.getContainer().setContents(FluidResource.of(Fluids.WATER), water.getCapacity() * 3 / 4, null);
        gas.getContainer().setContents(ChemicalResource.of(level.registryAccess().getOrThrow(ChemicalIds.CHLORINE)), gas.getCapacity(), null);
    }

    private static void checkContents(Level level, BlockPos center) {
        var energy = ((TileEntityUniversalCable) level.getBlockEntity(center.below())).getTransmitter().getTransmitterNetworkNN();
        var water = ((TileEntityMechanicalPipe) level.getBlockEntity(center)).getTransmitter().getTransmitterNetworkNN();
        var gas = ((TileEntityPressurizedTube) level.getBlockEntity(center.above())).getTransmitter().getTransmitterNetworkNN();
        if (energy.currentScale <= 0 || water.currentScale <= 0 || gas.currentScale <= 0 ||
              !water.getLastType().equals(FluidResource.of(Fluids.WATER)) || gas.getLastType().isEmpty()) {
            throw new AssertionError("Содержимое не дошло до клиента " + energy.currentScale + "/" + water.currentScale + "/" + gas.currentScale);
        }
    }

    private static void checkModels(Minecraft client, BlockPos center) {
        for (int y = -1; y <= 2; y++) {
            var pos = center.above(y);
            var state = client.level.getBlockState(pos);
            var model = client.getModelManager().getBlockStateModelSet().get(state);
            if (!(model instanceof DynamicBlockStateModel dynamic)) {
                throw new AssertionError("Отсутствует динамическая модель " + state + " " + model);
            }
            var parts = new ArrayList<BlockStateModelPart>();
            dynamic.collectParts(client.level, pos, state, RandomSource.create(1), parts);
            if (parts.size() != 6 || parts.stream().anyMatch(part -> part.getQuads(null).isEmpty())) {
                throw new AssertionError("Нет геометрии " + state);
            }
        }
    }
}

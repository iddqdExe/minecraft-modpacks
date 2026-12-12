package mekanism.render;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.text.EnumColor;
import mekanism.client.render.transmitter.TransmitterRenderState.TransporterRenderState;
import mekanism.common.component.containers.type.ContainerType;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.entity.EntityRobit;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.particle.LaserParticleData;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismEntityTypes;
import mekanism.common.registries.MekanismItems;
import mekanism.common.registries.MekanismModules;
import mekanism.common.registries.MekanismParticleTypes;
import mekanism.common.registries.MekanismRobitSkins;
import mekanism.common.tile.multiblock.TileEntityDynamicTank;
import mekanism.common.tile.transmitter.TileEntityLogisticalTransporter;
import mekanism.common.tile.transmitter.TileEntityMechanicalPipe;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import mekanism.port.neo.client.model.DynamicBlockStateModel;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.fluid.FluidResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

@SuppressWarnings("UnstableApiUsage")
public final class RenderGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksRender();
            var center = server.computeOnServer(RenderGameTest::place);
            context.waitTicks(125);
            world.getConnection().waitForChunksRender();
            context.runOnClient(client -> {
                boolean oit = client.gameRenderer.useImprovedTransparency();
                mekanism.common.Mekanism.logger.info("Проверка рендера мира, OIT={}", oit);
                if (oit != Boolean.getBoolean("mekanism.test.oit")) throw new AssertionError("Фактический режим OIT " + oit);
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
            context.runOnClient(client -> {
                for (int x = -3; x <= 3; x++) {
                    var transporter = client.level.getBlockEntity(center.above(2).east(x));
                    var state = client.getBlockEntityRenderDispatcher().tryExtractRenderState(transporter, 0, null, false);
                    if (state instanceof TransporterRenderState items && items.stacks.stream().anyMatch(stack ->
                          stack.color() == EnumColor.RED && !stack.item().isEmpty())) return;
                }
                throw new AssertionError("Нет предмета с цветом маршрута в рендере транспортёра");
            });
            context.runOnClient(client -> checkContents(client.level, center));
            server.runOnServer(s -> s.overworld().removeBlock(center, false));
            context.waitTicks(15);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("split");
            context.runOnClient(client -> {
                checkReach(client, center.west(), Direction.EAST, false);
                checkReach(client, center.east(), Direction.WEST, false);
            });
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(center, MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState()));
            context.waitTicks(30);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("joined");
            context.runOnClient(client -> checkModels(client, center));
            var previous = context.computeOnClient(client -> client.getModelManager().getBlockStateModelSet().get(client.level.getBlockState(center)));
            var reload = context.computeOnClient(Minecraft::reloadResourcePacks);
            context.waitFor(client -> reload.isDone(), 1200);
            reload.join();
            context.waitFor(client -> client.gui.overlay() == null, 1200);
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
            var corner = server.computeOnServer(RenderGameTest::machines);
            context.waitTicks(60);
            server.runOnServer(s -> {
                var tank = ((TileEntityDynamicTank) s.overworld().getBlockEntity(corner)).getMultiblock();
                if (!tank.isFormed()) throw new AssertionError("Не собран динамический бак");
                tank.getFluidTank().setContents(FluidResource.of(Fluids.LAVA), tank.getTankCapacity() / 2, null);
            });
            context.runOnClient(client -> {
                client.player.setYRot(180);
                client.player.setXRot(3);
            });
            context.waitTicks(42);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("machines");
            context.runOnClient(client -> {
                var level = client.level;
                var masters = BlockPos.betweenClosedStream(corner, corner.offset(3, 3, 3))
                      .map(level::getBlockEntity).filter(TileEntityDynamicTank.class::isInstance)
                      .map(TileEntityDynamicTank.class::cast).filter(TileEntityDynamicTank::isMaster).toList();
                if (masters.size() != 1 || masters.getFirst().getMultiblock().prevScale <= 0) throw new AssertionError("Нет уровня в баке");
                if (level.getEntitiesOfClass(EntityRobit.class, new AABB(corner).inflate(6)).size() != 2) throw new AssertionError("Нет Robit");
                var start = net.minecraft.world.phys.Vec3.atCenterOf(corner.offset(-3, 2, 2));
                for (var type : List.of(MekanismParticleTypes.JETPACK_FLAME.get(), MekanismParticleTypes.JETPACK_SMOKE.get(),
                      MekanismParticleTypes.SCUBA_BUBBLE.get(), MekanismParticleTypes.RADIATION.get(), new LaserParticleData(Direction.EAST, 2, 0.1F))) {
                    var particle = client.particleEngine.createParticle(type, start.x, start.y, start.z, 0, 0, 0);
                    if (particle == null) throw new AssertionError("Не создана частица " + type);
                }
            });
            context.waitTicks(2);
            context.takeScreenshot("particles");
            server.runOnServer(RenderGameTest::equipVision);
            context.waitTicks(24);
            context.takeScreenshot("vision");
            context.runOnClient(client -> {
                var fog = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData;
                boolean active = mekanism.client.ClientTickHandler.isVisionEnhancementOn(client.player);
                var head = client.player.getItemBySlot(EquipmentSlot.HEAD);
                mekanism.common.Mekanism.logger.info("Зрение клиента {}, модуль {}, энергия {}, цвет {}, туман {}",
                      active, ModuleHelper.get().getModuleContainerUnsafe(head).getIfEnabled(MekanismModules.VISION_ENHANCEMENT_UNIT) != null,
                      head.get(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get()), fog.color, fog.environmentalStart);
                var pipe = (TileEntityMechanicalPipe) client.level.getBlockEntity(center);
                var state = client.getBlockEntityRenderDispatcher().tryExtractRenderState(pipe, 0, null, false);
                if (!(state instanceof mekanism.client.render.transmitter.TransmitterRenderState.PipeRenderState water)) {
                    throw new AssertionError("Нет состояния рендера воды");
                }
                int rgb = net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(client.level, center);
                if ((water.fluidTint & 0xFFFFFF) != (rgb & 0xFFFFFF)) {
                    throw new AssertionError("Цвет воды " + Integer.toHexString(water.fluidTint) + ", биом " + Integer.toHexString(rgb));
                }
                if (!active || fog.environmentalStart != -8 || fog.color.y < 0.72F || fog.color.x > 0.47F || fog.color.z > 0.47F) {
                    throw new AssertionError("Туман модуля зрения " + fog.color + " " + fog.environmentalStart);
                }
            });
        }
    }

    private static void equipVision(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var helmet = new ItemStack(MekanismItems.MEKASUIT_HELMET.get());
        var access = ItemAccess.forStack(helmet);
        var type = MekanismModules.VISION_ENHANCEMENT_UNIT.getDelegate();
        var helper = ModuleHelper.get();
        try (var transaction = Transaction.openRoot()) {
            var container = helper.getModuleContainer(helmet);
            if (container == null || container.addModule(player.registryAccess(), access, type, 1, transaction) != 1) {
                throw new AssertionError("Не установлен модуль зрения");
            }
            helper.getModuleContainerUnsafe(access.getResource()).get(type).toggleEnabled(access, player, Component.literal("Vision"), transaction);
            // Ёмкость обычного шлема 400, а на один тик зрения нужно 500.
            var energy = MekanismModules.ENERGY_UNIT.getDelegate();
            if (helper.getModuleContainerUnsafe(access.getResource()).addModule(player.registryAccess(), access, energy, 8, transaction) != 8) {
                throw new AssertionError("Нет расширения ёмкости шлема");
            }
            transaction.commit();
        }
        var charged = ContainerType.ENERGY.getFilledVariant(access, null);
        player.setItemSlot(EquipmentSlot.HEAD, charged);
        mekanism.common.Mekanism.logger.info("Шлем сервера, модуль {}, энергия {}",
              helper.getModuleContainerUnsafe(charged).getIfEnabled(MekanismModules.VISION_ENHANCEMENT_UNIT) != null,
              charged.get(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get()));
    }

    private static BlockPos machines(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        var pos = player.blockPosition().offset(1, 0, -9);
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                for (int z = 0; z < 4; z++) {
                    int edges = (x % 3 == 0 ? 1 : 0) + (y % 3 == 0 ? 1 : 0) + (z % 3 == 0 ? 1 : 0);
                    if (edges > 0) level.setBlockAndUpdate(pos.offset(x, y, z),
                          edges > 1 ? MekanismBlocks.DYNAMIC_TANK.defaultState() : MekanismBlocks.STRUCTURAL_GLASS.defaultState());
                }
            }
        }
        for (int i = 0; i < 2; i++) {
            var pad = pos.offset(-2 - i, 0, 3);
            level.setBlockAndUpdate(pad, MekanismBlocks.CHARGEPAD.defaultState().rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_180));
            var skin = i == 0 ? MekanismRobitSkins.BASE : MekanismRobitSkins.ALLAY;
            var entity = MekanismEntityTypes.ROBIT.get().spawn(level, robit -> {
                robit.setHome(GlobalPos.of(level.dimension(), pad));
                robit.setOwnerUUID(player.getUUID(), null);
                robit.setSkin(skin, null);
                robit.setNoAi(true);
                robit.setYRot(0);
                robit.setYBodyRot(0);
            }, pad, EntitySpawnReason.SPAWN_ITEM_USE, true, false);
            if (entity == null || !entity.getSkinId().equals(skin)) throw new AssertionError("Нет Robit " + skin);
        }
        level.setBlockAndUpdate(pos.offset(-4, 0, 3), MekanismBlocks.PERSONAL_CHEST.defaultState());
        level.setBlockAndUpdate(pos.offset(-5, 0, 3), MekanismBlocks.SEISMIC_VIBRATOR.defaultState());
        level.setBlockAndUpdate(pos.offset(-3, 0, 1), MekanismBlocks.CRUSHER.defaultState());
        return pos;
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
        var row = center.above(2);
        level.setBlockAndUpdate(row.east(4), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(row.west(4), Blocks.BARREL.defaultBlockState());
        var first = (TileEntityLogisticalTransporter) level.getBlockEntity(row.west(3));
        first.getTransmitter().setConnectionTypeRaw(Direction.WEST, ConnectionType.PULL);
        first.getTransmitter().setColor(EnumColor.RED);
        first.sendUpdatePacket();
        level.setBlockAndUpdate(center.east(3).north().above(), MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState());
        level.setBlockAndUpdate(center.east(3).north().above(2), MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState());
        level.setBlockAndUpdate(center.east(3).north(), MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState());
        level.setBlockAndUpdate(center.west(2).north(), MekanismBlocks.BASIC_MECHANICAL_PIPE.defaultState());
        return center;
    }

    private static void fill(Level level, BlockPos center) {
        var barrel = (BarrelBlockEntity) level.getBlockEntity(center.above(2).west(4));
        barrel.setItem(0, new ItemStack(Blocks.DIAMOND_BLOCK, 64));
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

    private static void checkReach(Minecraft client, BlockPos pos, Direction side, boolean connected) {
        var state = client.level.getBlockState(pos);
        var model = (DynamicBlockStateModel) client.getModelManager().getBlockStateModelSet().get(state);
        var parts = new ArrayList<BlockStateModelPart>();
        model.collectParts(client.level, pos, state, RandomSource.create(1), parts);
        boolean touches = parts.stream().flatMap(part -> part.getQuads(null).stream()).anyMatch(quad -> {
            for (int i = 0; i < 4; i++) {
                var point = quad.position(i);
                float distance = (point.x() - 0.5F) * side.getStepX() + (point.y() - 0.5F) * side.getStepY() +
                      (point.z() - 0.5F) * side.getStepZ();
                if (distance > 0.499F) return true;
            }
            return false;
        });
        if (connected != touches) throw new AssertionError("Граница " + pos + " " + side + ", ожидаем стык " + connected);
    }

    private static void checkModels(Minecraft client, BlockPos center) {
        var elbow = center.east(3).north();
        checkReach(client, elbow, Direction.UP, true);
        checkReach(client, elbow.above(), Direction.DOWN, true);
        checkReach(client, elbow.above(), Direction.UP, true);
        checkReach(client, elbow.above(2), Direction.UP, false);
        checkReach(client, center.west(2), Direction.NORTH, true);
        for (int y = -1; y <= 2; y++) {
            var pos = center.above(y);
            var state = client.level.getBlockState(pos);
            var model = client.getModelManager().getBlockStateModelSet().get(state);
            if (!(model instanceof DynamicBlockStateModel dynamic)) {
                throw new AssertionError("Отсутствует динамическая модель " + state + " " + model);
            }
            if (client.getBlockEntityRenderDispatcher().getRenderer(client.level.getBlockEntity(pos)) == null) {
                throw new AssertionError("Нет рендерера " + state);
            }
            checkReach(client, pos, Direction.WEST, true);
            checkReach(client, pos, Direction.EAST, true);
            checkReach(client, pos, Direction.NORTH, false);
            var parts = new ArrayList<BlockStateModelPart>();
            dynamic.collectParts(client.level, pos, state, RandomSource.create(1), parts);
            if (parts.size() != 6 || parts.stream().anyMatch(part -> part.getQuads(null).isEmpty())) {
                throw new AssertionError("Нет геометрии " + state);
            }
        }
    }
}

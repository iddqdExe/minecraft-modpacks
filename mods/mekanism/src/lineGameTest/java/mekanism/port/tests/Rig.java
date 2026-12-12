package mekanism.port.tests;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import mekanism.api.MekanismRegistries;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.port.bridge.ChemicalBridge;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import team.reborn.energy.api.EnergyStorage;

public final class Rig implements ModInitializer {
    static final String ROOM = "mekanism_gametest:line";
    static final BlockPos A = new BlockPos(2, 2, 3);

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var nbt = new CompoundTag();
            var size = new ListTag();
            for (int n : new int[]{16, 7, 12}) size.add(IntTag.valueOf(n));
            nbt.put("size", size);
            nbt.put("palette", new ListTag());
            nbt.put("entities", new ListTag());
            nbt.put("blocks", new ListTag());
            server.getStructureTemplateManager().getOrCreate(Identifier.parse(ROOM)).load(BuiltInRegistries.BLOCK, nbt);
        });
    }

    private static final java.util.Map<GameTestHelper, Probe> probes = new java.util.IdentityHashMap<>();

    private static final class Probe {
        final BlockPos center;
        final List<BlockPos> updates = new ArrayList<>();

        Probe(BlockPos center) {
            this.center = center;
        }
    }

    static void watch(GameTestHelper test, BlockPos relative) {
        probes.put(test, new Probe(test.absolutePos(relative)));
    }

    public static void countUpdate(BlockPos pos) {
        for (var probe : probes.values()) {
            if (probe.center.distManhattan(pos) <= 6) probe.updates.add(pos.immutable());
        }
    }

    static int stopWatching(GameTestHelper test) {
        return stopWatchingPositions(test).size();
    }

    static List<BlockPos> stopWatchingPositions(GameTestHelper test) {
        return probes.remove(test).updates;
    }

    static <T extends BlockEntity> T place(GameTestHelper test, BlockPos pos, Block block, Class<T> type) {
        var state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        }
        test.setBlock(pos, state);
        T tile = test.getBlockEntity(pos, type);
        tile.applyComponentsFromItemStack(new ItemStack(block));
        return tile;
    }

    static void side(ISideConfiguration tile, TransmissionType type, Direction direction, DataType mode) {
        var config = tile.getConfig().getConfig(type);
        var side = RelativeSide.fromDirections(tile.getDirection(), direction);
        if (!config.supports(mode)) throw new IllegalArgumentException(type + "/" + mode);
        if (config.setDataType(mode, side)) tile.getConfig().sideChanged(type, side);
    }

    static void eject(ISideConfiguration tile, TransmissionType type, Direction direction, DataType mode) {
        side(tile, type, direction, mode);
        tile.getConfig().getConfig(type).setEjecting(true);
    }

    static void pull(GameTestHelper test, BlockPos pos, Direction dir) {
        test.getBlockEntity(pos, TileEntityTransmitter.class).getTransmitter()
                .setConnectionTypeRaw(dir, mekanism.common.lib.transmitter.ConnectionType.PULL);
    }

    static EnergyStorage port(GameTestHelper test, BlockPos pos, Direction dir) {
        return Objects.requireNonNull(EnergyStorage.SIDED.find(test.getLevel(), test.absolutePos(pos), dir), "Energy " + pos + dir);
    }

    static void charge(GameTestHelper test, BlockPos pos, Direction dir, long amount) {
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(amount, port(test, pos, dir).insert(amount, tx), "Приём энергии " + pos);
            tx.commit();
        }
    }

    static <T> void fill(GameTestHelper test, Storage<T> port, T resource, long amount) {
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(amount, port.insert(resource, amount, tx), "Приём " + resource);
            tx.commit();
        }
    }

    static ChemicalResource chemical(GameTestHelper test, String id) {
        return ChemicalResource.of(test.getLevel().registryAccess().getOrThrow(ResourceKey.create(MekanismRegistries.Keys.CHEMICAL, Mekanism.rl(id))));
    }

    static Storage<ChemicalResource> chemicals(GameTestHelper test, BlockPos pos, Direction side) {
        return Objects.requireNonNull(ChemicalBridge.toFabric(Capabilities.CHEMICAL.block().getCapability(
                test.getLevel(), test.absolutePos(pos), side)), "Chemical " + pos + side);
    }
}

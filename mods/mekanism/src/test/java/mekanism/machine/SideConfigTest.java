package mekanism.machine;

import java.util.EnumMap;
import java.util.Map;
import mekanism.TestBootstrap;
import mekanism.api.RelativeSide;
import mekanism.api.SerializationConstants;
import mekanism.common.component.component.AttachedSideConfig;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.EnergySlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.tile.component.config.DataType.EXTRA;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.common.tile.component.config.DataType.INPUT_OUTPUT;
import static mekanism.common.tile.component.config.DataType.NONE;
import static mekanism.common.tile.component.config.DataType.OUTPUT;
import static org.junit.jupiter.api.Assertions.*;

class SideConfigTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    // Слоты как у TileEntityMetallurgicInfuser. Начальные стороны загружаются из компонента предмета.
    private static Map<TransmissionType, ConfigInfo> config() {
        var channels = new EnumMap<TransmissionType, ConfigInfo>(TransmissionType.class);
        var items = new ConfigInfo();
        items.addSlotInfo(INPUT, new InventorySlotInfo(true, false));
        items.addSlotInfo(OUTPUT, new InventorySlotInfo(false, true));
        items.addSlotInfo(INPUT_OUTPUT, new InventorySlotInfo(true, true));
        items.addSlotInfo(EXTRA, new InventorySlotInfo(true, false));
        items.addSlotInfo(DataType.ENERGY, new InventorySlotInfo(true, false));
        channels.put(ITEM, items);
        var energy = new ConfigInfo();
        energy.addSlotInfo(INPUT, new EnergySlotInfo(true, false, null));
        channels.put(ENERGY, energy);
        var chemicals = new ConfigInfo();
        chemicals.addSlotInfo(INPUT, new ChemicalSlotInfo(true, false));
        chemicals.addSlotInfo(OUTPUT, new ChemicalSlotInfo(false, true));
        chemicals.addSlotInfo(INPUT_OUTPUT, new ChemicalSlotInfo(true, true));
        channels.put(CHEMICAL, chemicals);
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, RegistryAccess.EMPTY);
        TileComponentConfig.write(out, AttachedSideConfig.ADVANCED_MACHINE.configInfo(), true);
        read(out.buildResult(), channels);
        return channels;
    }

    private static void read(CompoundTag tag, Map<TransmissionType, ConfigInfo> channels) {
        TileComponentConfig.read(TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag), channels);
    }

    private static DataType mode(ConfigInfo info, Direction front, Direction side) {
        var relative = RelativeSide.fromDirections(front, side);
        assertEquals(side, relative.getDirection(front));
        return info.getDataType(relative);
    }

    @Test
    void defaultsRotateWithFrontAndChannelsCycleIndependently() {
        var channels = config();
        for (var front : Direction.Plane.HORIZONTAL) {
            assertEquals(INPUT, mode(channels.get(ITEM), front, front));
            assertEquals(OUTPUT, mode(channels.get(ITEM), front, front.getCounterClockWise()));
            assertEquals(DataType.ENERGY, mode(channels.get(ITEM), front, front.getOpposite()));
            assertEquals(EXTRA, mode(channels.get(ITEM), front, Direction.DOWN));
            assertEquals(OUTPUT, mode(channels.get(CHEMICAL), front, front.getCounterClockWise()));
            for (var side : Direction.values()) assertEquals(INPUT, mode(channels.get(ENERGY), front, side));
        }
        var original = AttachedSideConfig.create(channels);
        for (var entry : channels.entrySet()) {
            int count = entry.getKey() == ITEM ? 6 : entry.getKey() == ENERGY ? 2 : 4;
            assertEquals(count, entry.getValue().getSupportedDataTypes().size());
            for (var side : RelativeSide.VALUES) {
                for (int pass = 0; pass < count; pass++) entry.getValue().incrementDataType(side);
                assertEquals(original, AttachedSideConfig.create(channels));
            }
        }
    }

    @Test
    void restoreRejectsInvalidModesForEachChannel() {
        var channels = config();
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, RegistryAccess.EMPTY);
        out.child(ITEM.getTransmission()).putIntArray(SerializationConstants.CONFIG, new int[]{-1});
        out.child(ENERGY.getTransmission()).putIntArray(SerializationConstants.CONFIG, new int[]{OUTPUT.ordinal()});
        out.child(CHEMICAL.getTransmission()).putIntArray(SerializationConstants.CONFIG, new int[]{DataType.ENERGY.ordinal(), NONE.ordinal()});
        read(out.buildResult(), channels);
        assertEquals(INPUT, channels.get(ITEM).getDataType(RelativeSide.FRONT));
        assertEquals(INPUT, channels.get(ENERGY).getDataType(RelativeSide.FRONT));
        assertEquals(INPUT, channels.get(CHEMICAL).getDataType(RelativeSide.FRONT));
        assertEquals(NONE, channels.get(CHEMICAL).getDataType(RelativeSide.LEFT));
    }
}

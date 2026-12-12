package mekanism.machine;

import java.util.ArrayList;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static mekanism.machine.SideConfig.*;
import static org.junit.jupiter.api.Assertions.*;

class SideConfigTest {
    @Test
    void defaultsRotateWithFrontAndChannelsCycleIndependently() {
        var sides = new SideConfig();
        for (var front : Direction.Plane.HORIZONTAL) {
            assertEquals(INPUT, sides.mode(ITEM, front, front));
            assertEquals(OUTPUT, sides.mode(ITEM, front, front.getCounterClockWise()));
            assertEquals(BATTERY, sides.mode(ITEM, front, front.getOpposite()));
            assertEquals(EXTRA, sides.mode(ITEM, front, Direction.DOWN));
            assertEquals(OUTPUT, sides.mode(CHEMICAL, front, front.getCounterClockWise()));
            for (var side : Direction.values()) assertEquals(INPUT, sides.mode(ENERGY, front, side));
        }
        var original = sides.save();
        for (int i = 0; i < original.size(); i++) {
            int count = i < ENERGY ? 6 : i < CHEMICAL ? 2 : 4;
            for (int pass = 0; pass < count; pass++) sides.cycle(i);
            assertEquals(original, sides.save());
        }
    }

    @Test
    void restoreRejectsInvalidModesForEachChannel() {
        var settings = new SideConfig();
        var saved = new ArrayList<>(settings.save());
        saved.set(ITEM, -1);
        saved.set(ENERGY, OUTPUT);
        saved.set(CHEMICAL, BATTERY);
        saved.set(CHEMICAL + 1, OFF);
        settings.restore(saved);
        assertEquals(INPUT, settings.get(ITEM));
        assertEquals(INPUT, settings.get(ENERGY));
        assertEquals(INPUT, settings.get(CHEMICAL));
        assertEquals(OFF, settings.get(CHEMICAL + 1));
    }
}

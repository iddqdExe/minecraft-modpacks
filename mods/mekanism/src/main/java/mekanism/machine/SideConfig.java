package mekanism.machine;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Direction;

/** Порядок как у RelativeSide и настройки AttachedSideConfig.ADVANCED_MACHINE. */
public final class SideConfig {
    public static final int ITEM = 0, ENERGY = 6, CHEMICAL = 12;
    public static final int OFF = 0, INPUT = 1, OUTPUT = 2, BOTH = 3, EXTRA = 4, BATTERY = 5;
    private final int[] modes = {
        INPUT, INPUT, OUTPUT, BATTERY, INPUT, EXTRA,
        INPUT, INPUT, INPUT, INPUT, INPUT, INPUT,
        INPUT, INPUT, OUTPUT, INPUT, INPUT, INPUT
    };

    private static int relative(Direction facing, Direction side) {
        if (side == Direction.UP) return 4;
        if (side == Direction.DOWN) return 5;
        if (side == facing) return 0;
        if (side == facing.getClockWise()) return 1;
        if (side == facing.getCounterClockWise()) return 2;
        return 3;
    }

    public int mode(int channel, Direction facing, Direction side) {
        if (side == null) return channel == ENERGY ? INPUT : BOTH;
        return modes[channel + relative(facing, side)];
    }

    private static int limit(int index) {
        return index < ENERGY ? BATTERY : index < CHEMICAL ? INPUT : BOTH;
    }

    public int get(int index) { return modes[index]; }

    public void cycle(int index) {
        modes[index] = (modes[index] + 1) % (limit(index) + 1);
    }

    public List<Integer> save() { return Arrays.stream(modes).boxed().toList(); }

    public void restore(List<Integer> saved) {
        if (saved.size() != modes.length) return;
        for (int i = 0; i < modes.length; i++) {
            int value = saved.get(i);
            if (value >= OFF && value <= limit(i)) modes[i] = value;
        }
    }
}

package mekanism.port.neo.event.tick;

import net.minecraft.world.level.Level;

public interface LevelTickEvent {
    record Post(Level getLevel, boolean hasTime) implements LevelTickEvent {}
}

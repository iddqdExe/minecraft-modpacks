package mekanism.port.neo.event.level;

import net.minecraft.world.level.LevelAccessor;

public interface LevelEvent {
    record Load(LevelAccessor getLevel) implements LevelEvent {}
    record Unload(LevelAccessor getLevel) implements LevelEvent {}
}

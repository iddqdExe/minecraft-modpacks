package mekanism.port.neo.event.tick;

import net.minecraft.world.entity.player.Player;

public interface PlayerTickEvent {
    record Post(Player getEntity) implements PlayerTickEvent {}
}

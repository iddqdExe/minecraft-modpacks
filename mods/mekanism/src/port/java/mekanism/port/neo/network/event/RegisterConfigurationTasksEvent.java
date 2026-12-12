package mekanism.port.neo.network.event;

import mekanism.port.neo.network.configuration.ICustomConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

public record RegisterConfigurationTasksEvent(ServerConfigurationPacketListenerImpl getListener) {
    public void register(ICustomConfigurationTask task) {
        getListener.addTask(task);
    }
}

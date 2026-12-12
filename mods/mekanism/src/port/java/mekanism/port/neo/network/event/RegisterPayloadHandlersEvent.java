package mekanism.port.neo.network.event;

import java.util.Objects;
import mekanism.port.bus.api.IEventBus;
import mekanism.port.neo.network.configuration.ProtocolVersion;
import mekanism.port.neo.network.registration.PayloadRegistrar;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;

/** Общие пакеты регистрируются до подключения, задачи настройки создаются для каждого соединения. */
public final class RegisterPayloadHandlersEvent {
    private PayloadRegistrar registrar;

    public PayloadRegistrar registrar(String version) {
        if (registrar == null) {
            registrar = new PayloadRegistrar(version);
        } else if (!registrar.version().equals(version)) {
            throw new IllegalStateException("Conflicting Mekanism network versions");
        }
        return registrar;
    }

    public static void register(IEventBus modEventBus) {
        var event = modEventBus.post(new RegisterPayloadHandlersEvent());
        var protocol = ProtocolVersion.register(Objects.requireNonNull(event.registrar, "Missing Mekanism packet handler"));
        ServerConfigurationConnectionEvents.CONFIGURE.register((listener, server) -> {
            if (protocol.begin(listener)) {
                modEventBus.post(new RegisterConfigurationTasksEvent(listener));
            }
        });
    }
}

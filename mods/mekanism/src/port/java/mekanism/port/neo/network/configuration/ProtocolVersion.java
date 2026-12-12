package mekanism.port.neo.network.configuration;

import io.netty.buffer.ByteBuf;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import mekanism.port.neo.network.registration.PayloadRegistrar;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

/** Версия регистратора NeoForge проверяется до первой передачи данных Mekanism. */
public record ProtocolVersion(String version) implements CustomPacketPayload {
    public static final Type<ProtocolVersion> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mekanism", "network_version"));
    public static final StreamCodec<ByteBuf, ProtocolVersion> CODEC = ByteBufCodecs.stringUtf8(64).map(ProtocolVersion::new, ProtocolVersion::version);
    private static final ConfigurationTask.Type CHECK = new ConfigurationTask.Type(TYPE.id().toString());
    private static final Set<ServerConfigurationPacketListenerImpl> pending = ConcurrentHashMap.newKeySet();

    @Override
    public Type<ProtocolVersion> type() {
        return TYPE;
    }

    public static ProtocolVersion register(PayloadRegistrar registrar) {
        var local = new ProtocolVersion(registrar.version());
        registrar.configurationToClient(TYPE, CODEC, (remote, context) -> {
            if (local.equals(remote)) {
                context.reply(local);
            } else {
                context.disconnect(local.mismatch(remote));
            }
        });
        PayloadTypeRegistry.serverboundConfiguration().register(TYPE, CODEC);
        ServerConfigurationNetworking.registerGlobalReceiver(TYPE, (remote, context) -> context.server().execute(() -> {
            var listener = context.packetListener();
            if (!pending.remove(listener)) {
                context.responseSender().disconnect(Component.literal("Unexpected Mekanism version response"));
            } else if (local.equals(remote)) {
                listener.completeTask(CHECK);
            } else {
                context.responseSender().disconnect(local.mismatch(remote));
            }
        }));
        ServerConfigurationConnectionEvents.DISCONNECT.register((listener, server) -> pending.remove(listener));
        return local;
    }

    private Component mismatch(ProtocolVersion remote) {
        return Component.literal("Mekanism network version mismatch. Expected " + version + ", received " + remote.version);
    }

    public boolean begin(ServerConfigurationPacketListenerImpl listener) {
        if (!ServerConfigurationNetworking.canSend(listener, TYPE)) {
            listener.disconnect(Component.literal("Mekanism Fabric " + version + " is required"));
            return false;
        }
        listener.addTask(new ICustomConfigurationTask() {
            @Override
            public void run(Consumer<CustomPacketPayload> sender) {
                pending.add(listener);
                sender.accept(ProtocolVersion.this);
            }

            @Override
            public ConfigurationTask.Type type() {
                return CHECK;
            }
        });
        return true;
    }
}

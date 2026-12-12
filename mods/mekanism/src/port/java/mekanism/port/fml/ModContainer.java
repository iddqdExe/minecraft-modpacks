package mekanism.port.fml;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import fuzs.forgeconfigapiport.fabric.api.v5.ModConfigEvents;
import mekanism.port.fml.event.config.ModConfigEvent;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;

public record ModContainer(ModMetadata getModInfo) {
    // Только SERVER в FCAP передаёт серверные значения подключившемуся клиенту.
    public static final ModConfig.Type SYNCED = ModConfig.Type.SERVER;
    public static final ModConfig.Type LOCAL = ModConfig.Type.COMMON;

    public void bindConfigEvents() {
        String id = getModInfo.getId();
        ModConfigEvents.loading(id).register(c -> ModLoader.postEvent(new ModConfigEvent.Loading(c)));
        ModConfigEvents.reloading(id).register(c -> ModLoader.postEvent(new ModConfigEvent.Reloading(c)));
        ModConfigEvents.unloading(id).register(c -> ModLoader.postEvent(new ModConfigEvent.Unloading(c)));
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String file) {
        ConfigRegistry.INSTANCE.register(getModInfo.getId(), type, spec, file);
    }
}

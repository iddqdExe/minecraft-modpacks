package mekanism.port.generators;

import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
import mekanism.generators.common.MekanismGenerators;
import net.fabricmc.api.ClientModInitializer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

public final class GeneratorsClientFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigScreenFactoryRegistry.INSTANCE.register(MekanismGenerators.MODID, ConfigurationScreen::new);
    }
}

package mekanism.port.generators;

import mekanism.generators.common.MekanismGenerators;
import mekanism.port.fml.ModList;
import mekanism.port.fml.ModLoader;
import net.fabricmc.api.ModInitializer;

public final class GeneratorsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        var container = ModList.get().getModContainerById(MekanismGenerators.MODID).orElseThrow();
        container.bindConfigEvents();
        new MekanismGenerators(container, ModLoader.BUS);
    }
}

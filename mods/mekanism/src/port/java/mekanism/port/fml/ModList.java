package mekanism.port.fml;

import java.util.Optional;
import java.util.List;
import mekanism.port.neoforgespi.language.ModFileScanData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class ModList {
    private static final ModList INSTANCE = new ModList();
    private ModList() {}
    public static ModList get() { return INSTANCE; }
    public List<ModFileScanData> getAllScanData() {
        var loader = FabricLoader.getInstance();
        var data = new java.util.ArrayList<ModFileScanData>();
        data.add(ModFileScanData.scan(loader.getModContainer("mekanism").orElseThrow(), "mekanism/common"));
        for (var entry : loader.getEntrypointContainers("mekanism:module", ModInitializer.class)) {
            data.add(ModFileScanData.scan(entry.getProvider(), "mekanism"));
        }
        return List.copyOf(data);
    }
    public boolean isLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }
    public Optional<ModContainer> getModContainerById(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(value -> new ModContainer(value.getMetadata()));
    }
}

package mekanism.port.fml;

import java.util.Optional;
import java.util.List;
import mekanism.port.neoforgespi.language.ModFileScanData;
import net.fabricmc.loader.api.FabricLoader;

public final class ModList {
    private static final ModList INSTANCE = new ModList();
    private ModList() {}
    public static ModList get() { return INSTANCE; }
    public List<ModFileScanData> getAllScanData() {
        return List.of(ModFileScanData.scan(FabricLoader.getInstance().getModContainer("mekanism").orElseThrow()));
    }
    public boolean isLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }
    public Optional<ModContainer> getModContainerById(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(value -> new ModContainer(value.getMetadata()));
    }
}

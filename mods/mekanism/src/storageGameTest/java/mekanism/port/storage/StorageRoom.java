package mekanism.port.storage;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;

public final class StorageRoom implements ModInitializer {
    static final String ROOM = "mekanism_gametest:storage";

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var nbt = new CompoundTag();
            var size = new ListTag();
            for (int n : new int[]{13, 8, 10}) size.add(IntTag.valueOf(n));
            nbt.put("size", size);
            nbt.put("palette", new ListTag());
            nbt.put("entities", new ListTag());
            nbt.put("blocks", new ListTag());
            server.getStructureTemplateManager().getOrCreate(Identifier.parse(ROOM)).load(BuiltInRegistries.BLOCK, nbt);
        });
    }
}

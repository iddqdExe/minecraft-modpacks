package com.aetherteam.aetherii.world;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;

import java.util.Set;

public class AetherIIPoi {
    public static Holder.Reference<PoiType> AETHER_PORTAL;

    public static void init() {
        var id = Identifier.fromNamespaceAndPath(AetherII.MODID, "aether_portal");
        // Поиск выхода через PoiManager требует индекса состояний, который заполняет PoiTypes.register.
        PoiTypes.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE,
                ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id),
                Set.copyOf(AetherIIBlocks.AETHER_PORTAL.getStateDefinition().getPossibleStates()), 0, 1);
        AETHER_PORTAL = BuiltInRegistries.POINT_OF_INTEREST_TYPE.get(id).orElseThrow();
    }
}

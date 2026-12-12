package mekanism.port.neo.registries.datamaps;

import com.mojang.serialization.Codec;
import java.util.Map;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.Chemical;
import mekanism.api.datamaps.IMekanismDataMapTypes;
import mekanism.api.datamaps.chemical.attribute.HeatedCoolant;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** Только данные для синтетических рецептов бойлера. Серверу не нужны JEI и классы категорий. */
public record BoilerCoolantsPayload(Map<ResourceKey<Chemical>, HeatedCoolant> values) implements CustomPacketPayload {
    public static final Type<BoilerCoolantsPayload> TYPE = new Type<>(Identifier.parse("mekanism:boiler_recipe_coolants"));

    @Override public Type<BoilerCoolantsPayload> type() { return TYPE; }

    public static void register() {
        var codec = Codec.unboundedMap(ResourceKey.codec(MekanismRegistries.Keys.CHEMICAL), HeatedCoolant.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TYPE,
                ByteBufCodecs.fromCodecWithRegistries(codec).map(BoilerCoolantsPayload::new, BoilerCoolantsPayload::values));
        // До фазы синхронизации рецептов Fabric. При /reload карты публикуются только на
        // END_DATA_PACK_RELOAD, поэтому здесь читаем новый слой без замены серверной карты.
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (!ServerPlayNetworking.canSend(player, TYPE)) return;
            var server = player.level().getServer();
            var registries = server.registryAccess();
            var type = IMekanismDataMapTypes.INSTANCE.heatedChemicalCoolant();
            var values = joined ? type.getDataMap(registries.lookupOrThrow(type.registryKey()))
                    : DataMaps.read(type, registries, server.getResourceManager()).values();
            ServerPlayNetworking.send(player, new BoilerCoolantsPayload(values));
        });
    }
}

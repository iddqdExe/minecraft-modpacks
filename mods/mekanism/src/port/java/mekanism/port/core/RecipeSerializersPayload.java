package mekanism.port.core;

import io.netty.buffer.ByteBuf;
import java.util.Collection;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/** Fabric запрашивает сериализаторы до получения рецептов. Имена сторонних сериализаторов не задают тип рецепта. */
public record RecipeSerializersPayload(List<Identifier> serializers) implements CustomPacketPayload {
    public static final Type<RecipeSerializersPayload> TYPE = new Type<>(Identifier.parse("mekanism:recipe_serializers"));
    public static final StreamCodec<ByteBuf, RecipeSerializersPayload> CODEC = Identifier.STREAM_CODEC
            .apply(ByteBufCodecs.list(4096)).map(RecipeSerializersPayload::new, RecipeSerializersPayload::serializers);

    @Override public Type<RecipeSerializersPayload> type() { return TYPE; }

    public static RecipeSerializersPayload from(Collection<RecipeHolder<?>> recipes) {
        return new RecipeSerializersPayload(recipes.stream().map(RecipeHolder::value)
                .filter(recipe -> recipe.getType() == RecipeType.CRAFTING || recipe.getType() == RecipeType.SMELTING)
                .map(recipe -> BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer())).distinct().sorted().toList());
    }

    public void enableKnownSerializers() {
        for (var id : serializers) {
            BuiltInRegistries.RECIPE_SERIALIZER.getOptional(id).ifPresent(RecipeSynchronization::synchronizeRecipeSerializer);
        }
    }

    static void register() {
        PayloadTypeRegistry.clientboundConfiguration().register(TYPE, CODEC);
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.register((listener, server) -> {
            if (ServerConfigurationNetworking.canSend(listener, TYPE)) {
                ServerConfigurationNetworking.send(listener, from(server.getRecipeManager().getRecipes()));
            }
        });
    }
}

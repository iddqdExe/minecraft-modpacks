package mekanism.port.core;

import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.port.mixin.RecipeMapMixin;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.fabric.impl.recipe.sync.SyncedSerializerAwareConnection;
import net.fabricmc.fabric.mixin.recipe.sync.RecipeManagerAccessor;
import net.fabricmc.fabric.mixin.recipe.sync.ServerCommonPacketListenerImplAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;

/** Fabric запрашивает сериализаторы до получения рецептов. Имена сторонних сериализаторов не задают тип рецепта. */
public record RecipeSerializersPayload(List<Identifier> serializers) implements CustomPacketPayload {
    public static final Type<RecipeSerializersPayload> TYPE = new Type<>(Identifier.parse("mekanism:recipe_serializers"));
    public static final StreamCodec<ByteBuf, RecipeSerializersPayload> CODEC = Identifier.STREAM_CODEC
            .apply(ByteBufCodecs.list(4096)).map(RecipeSerializersPayload::new, RecipeSerializersPayload::serializers);

    @Override public Type<RecipeSerializersPayload> type() { return TYPE; }

    private static boolean selected(RecipeType<?> type) {
        return type == RecipeType.CRAFTING || type == RecipeType.SMELTING || type instanceof MekanismRecipeType<?, ?, ?, ?, ?>;
    }

    public static RecipeSerializersPayload from(Collection<RecipeHolder<?>> recipes) {
        return new RecipeSerializersPayload(recipes.stream().map(RecipeHolder::value)
                .filter(recipe -> selected(recipe.getType()))
                .map(recipe -> BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer())).distinct().sorted().toList());
    }

    public void enableKnownSerializers() {
        for (var id : serializers) {
            BuiltInRegistries.RECIPE_SERIALIZER.getOptional(id).ifPresent(RecipeSynchronization::synchronizeRecipeSerializer);
        }
    }

    // Согласованные возможности принадлежат соединению, а не UUID игрока или текущему миру.
    private static final Map<Connection, Set<Identifier>> SUPPORTED = Collections.synchronizedMap(new WeakHashMap<>());
    private static RecipeMap published;
    // BEFORE_CONFIGURE может прийти из сетевого потока. Там читаем только готовый снимок.
    private static volatile RecipeSerializersPayload active = new RecipeSerializersPayload(List.of());

    private static RecipeSerializersPayload publish(MinecraftServer server) {
        if (!server.isSameThread()) throw new IllegalStateException("Recipe sync outside server thread");
        var manager = server.getRecipeManager();
        var prepared = ((RecipeManagerAccessor) manager).getRecipes();
        if (prepared == published) return active;
        var index = ((RecipeMapMixin) prepared).mekanism$serializerIndex();
        // Индекс новой карты ещё не знает о впервые встреченных сериализаторах.
        // У Fabric единица синхронизации — сериализатор целиком, в том числе у других модов.
        var recipes = manager.getRecipes();
        var selection = from(recipes);
        var ids = Set.copyOf(selection.serializers());
        var missing = recipes.stream().filter(holder -> !index.containsKey(holder.value().getSerializer())
                && ids.contains(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer())));
        index.putAll(missing.collect(Collectors.groupingBy(holder -> holder.value().getSerializer())));
        selection.enableKnownSerializers();
        published = prepared;
        active = selection;
        return selection;
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(RecipeSerializersPayload::publish);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) publish(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            published = null;
            active = new RecipeSerializersPayload(List.of());
            SUPPORTED.clear();
        });
        // Фаза по умолчанию предшествует RECIPE_SYNC_EVENT_PHASE. END_DATA_PACK_RELOAD
        // оставляем для случая, когда во время перезагрузки нет игроков.
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            var selection = publish(player.level().getServer());
            var connection = ((ServerCommonPacketListenerImplAccessor) player.connection).getConnection();
            var known = SUPPORTED.get(connection);
            if (known == null) return;
            var sync = (SyncedSerializerAwareConnection) connection;
            var agreed = new ReferenceOpenHashSet<>(sync.fabric_getSyncedRecipeSerializers());
            for (var id : selection.serializers()) {
                if (known.contains(id)) BuiltInRegistries.RECIPE_SERIALIZER.getOptional(id).ifPresent(agreed::add);
            }
            sync.fabric_setSyncedRecipeSerializers(agreed);
        });
        PayloadTypeRegistry.clientboundConfiguration().register(TYPE, CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(TYPE, CODEC);
        ServerConfigurationNetworking.registerGlobalReceiver(TYPE, (packet, context) -> {
            var connection = ((ServerCommonPacketListenerImplAccessor) context.packetListener()).getConnection();
            SUPPORTED.put(connection, Set.copyOf(packet.serializers()));
        });
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.register((listener, server) -> {
            if (ServerConfigurationNetworking.canSend(listener, TYPE)) {
                ServerConfigurationNetworking.send(listener, active);
            }
        });
    }
}

package mekanism.port.neo.capabilities;

import net.fabricmc.fabric.api.lookup.v1.entity.EntityApiLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

/** Обработчики доступа к сущности находятся через Fabric API Lookup. */
public final class EntityCapability<T, C> {
    private final EntityApiLookup<T, C> lookup;

    private EntityCapability(EntityApiLookup<T, C> lookup) {
        this.lookup = lookup;
    }

    public static <T, C> EntityCapability<T, C> create(Identifier name, Class<T> type, Class<C> context) {
        return new EntityCapability<>(EntityApiLookup.get(name, type, context));
    }

    public static <T> EntityCapability<T, @Nullable Void> createVoid(Identifier name, Class<T> type) {
        return create(name, type, Void.class);
    }

    public Identifier name() {
        return lookup.getId();
    }

    public @Nullable T getCapability(Entity entity, @Nullable C context) {
        return lookup.find(entity, context);
    }

    public <E extends Entity> void register(EntityType<E> type, ICapabilityProvider<? super E, C, T> provider) {
        lookup.registerForType(provider::getCapability, type);
    }
}

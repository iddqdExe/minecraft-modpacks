package mekanism.port.neo.capabilities;

import java.util.function.Function;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import mekanism.port.neo.transfer.access.AccessItemContext;
import mekanism.port.neo.transfer.access.ItemAccess;

/**
 * Capability предмета поверх {@link ItemApiLookup} Fabric с контекстом ContainerItemContext.
 * ItemAccess Mekanism и контекст Fabric переводятся друг в друга.
 */
public final class ItemCapability<T, C> {
    private final Binding<T, C, ?, ?> binding;

    private ItemCapability(Binding<T, C, ?, ?> binding) {
        this.binding = binding;
    }

    public static <T, F> ItemCapability<T, ItemAccess> of(ItemApiLookup<F, ContainerItemContext> lookup, Function<F, T> fromFabric, Function<T, F> toFabric) {
        return new ItemCapability<>(new Binding<>(lookup, fromFabric, toFabric, AccessItemContext::of, ItemAccess::of));
    }

    public static <T, C> ItemCapability<T, C> create(Identifier name, Class<T> type, Class<C> context) {
        return new ItemCapability<>(new Binding<>(ItemApiLookup.get(name, type, context),
                Function.identity(), Function.identity(), Function.identity(), Function.identity()));
    }

    public static <T> ItemCapability<T, @Nullable Void> createVoid(Identifier name, Class<T> type) {
        return create(name, type, Void.class);
    }

    public Identifier name() {
        return binding.lookup().getId();
    }

    @Nullable
    public T getCapability(ItemStack stack, C context) {
        if (stack.isEmpty()) {
            return null;
        }
        return binding.find(stack, context);
    }

    /** Capability предмета, который лежит в месте доступа. */
    @Nullable
    @SuppressWarnings("unchecked")
    public T getCapability(ItemAccess access) {
        return access.getCapability((ItemCapability<T, ItemAccess>) this);
    }

    public void registerForItems(ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
        binding.register(provider, items);
    }

    private record Binding<T, C, F, D>(ItemApiLookup<F, D> lookup, Function<F, T> fromFabric, Function<T, F> toFabric,
                                       Function<C, D> toContext, Function<D, C> fromContext) {
        @Nullable
        T find(ItemStack stack, C access) {
            F found = lookup.find(stack, toContext.apply(access));
            return found == null ? null : fromFabric.apply(found);
        }

        void register(ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
            lookup.registerForItems((stack, context) -> {
                T value = provider.getCapability(stack, fromContext.apply(context));
                return value == null ? null : toFabric.apply(value);
            }, items);
        }
    }
}

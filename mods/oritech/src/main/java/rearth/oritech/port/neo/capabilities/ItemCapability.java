package rearth.oritech.port.neo.capabilities;

import java.util.function.Function;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import rearth.oritech.port.neo.transfer.access.AccessItemContext;
import rearth.oritech.port.neo.transfer.access.ItemAccess;

/**
 * Capability предмета поверх {@link ItemApiLookup} Fabric с контекстом ContainerItemContext.
 * ItemAccess Oritech и контекст Fabric переводятся друг в друга.
 */
public final class ItemCapability<T, C> {
    private final Binding<T, ?> binding;

    private ItemCapability(Binding<T, ?> binding) {
        this.binding = binding;
    }

    public static <T, F> ItemCapability<T, ItemAccess> of(ItemApiLookup<F, ContainerItemContext> lookup, Function<F, T> fromFabric, Function<T, F> toFabric) {
        return new ItemCapability<>(new Binding<>(lookup, fromFabric, toFabric));
    }

    @Nullable
    public T getCapability(ItemStack stack, C context) {
        if (stack.isEmpty()) {
            return null;
        }
        return binding.find(stack, (ItemAccess) context);
    }

    /** Capability предмета, который лежит в месте доступа. */
    @Nullable
    @SuppressWarnings("unchecked")
    public T getCapability(ItemAccess access) {
        return access.getCapability((ItemCapability<T, ItemAccess>) this);
    }

    @SuppressWarnings("unchecked")
    public void registerForItems(ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
        binding.register((ICapabilityProvider<ItemStack, ItemAccess, T>) (Object) provider, items);
    }

    private record Binding<T, F>(ItemApiLookup<F, ContainerItemContext> lookup, Function<F, T> fromFabric, Function<T, F> toFabric) {
        @Nullable
        T find(ItemStack stack, ItemAccess access) {
            F found = lookup.find(stack, AccessItemContext.of(access));
            return found == null ? null : fromFabric.apply(found);
        }

        void register(ICapabilityProvider<ItemStack, ItemAccess, T> provider, ItemLike... items) {
            lookup.registerForItems((stack, context) -> {
                T value = provider.getCapability(stack, ItemAccess.of(context));
                return value == null ? null : toFabric.apply(value);
            }, items);
        }
    }
}

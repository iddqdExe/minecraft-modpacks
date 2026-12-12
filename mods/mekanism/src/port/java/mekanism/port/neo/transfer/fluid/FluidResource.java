package mekanism.port.neo.transfer.fluid;

import com.mojang.serialization.Codec;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import mekanism.port.neo.fluids.FluidInstance;
import mekanism.port.neo.fluids.FluidStack;
import mekanism.port.neo.fluids.FluidStackTemplate;
import mekanism.port.neo.fluids.FluidType;
import mekanism.port.neo.transfer.resource.DataComponentHolderResource;

/** Жидкость с компонентами без количества. */
public final class FluidResource implements DataComponentHolderResource<Fluid>, FluidInstance {
    public static final FluidResource EMPTY = new FluidResource(FluidStack.EMPTY);

    public static final Codec<FluidResource> CODEC = FluidStack.fixedAmountCodec(FluidType.BUCKET_VOLUME)
            .xmap(FluidResource::of, resource -> resource.toStack(FluidType.BUCKET_VOLUME));
    public static final Codec<FluidResource> OPTIONAL_CODEC = FluidStack.OPTIONAL_CODEC
            .xmap(FluidResource::of, resource -> resource.toStack(FluidType.BUCKET_VOLUME));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidResource> STREAM_CODEC = FluidStack.STREAM_CODEC
            .map(FluidResource::of, resource -> resource.toStack(FluidType.BUCKET_VOLUME));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidResource> OPTIONAL_STREAM_CODEC = FluidStack.OPTIONAL_STREAM_CODEC
            .map(FluidResource::of, resource -> resource.toStack(FluidType.BUCKET_VOLUME));

    /** Стопка в 1 mB: держим тип и компоненты. */
    private final FluidStack inner;

    private FluidResource(FluidStack inner) {
        this.inner = inner;
    }

    public static FluidResource of(FluidStack stack) {
        return stack.isEmpty() ? EMPTY : new FluidResource(stack.copyWithAmount(1));
    }

    public static FluidResource of(@Nullable FluidStackTemplate template) {
        return template == null ? EMPTY : of(template.create());
    }

    public static FluidResource of(Fluid fluid) {
        return of(new FluidStack(fluid, 1));
    }

    public static FluidResource of(Fluid fluid, DataComponentPatch patch) {
        return of(new FluidStack(fluid.builtInRegistryHolder(), 1, patch));
    }

    public static FluidResource of(Holder<Fluid> fluid) {
        return of(new FluidStack(fluid, 1));
    }

    public static FluidResource of(Holder<Fluid> holder, DataComponentPatch patch) {
        return of(new FluidStack(holder, 1, patch));
    }

    @Override
    public Fluid value() {
        return inner.getFluid();
    }

    public Fluid getFluid() {
        return inner.getFluid();
    }

    @Override
    public Holder<Fluid> typeHolder() {
        return inner.typeHolder();
    }

    public FluidType getFluidType() {
        return inner.getFluidType();
    }

    @Override
    public boolean isEmpty() {
        return inner.isEmpty();
    }

    public FluidResource withMergedPatch(DataComponentPatch patch) {
        if (isEmpty() || patch.isEmpty()) {
            return this;
        }
        var stack = inner.copy();
        stack.applyComponents(patch);
        return new FluidResource(stack);
    }

    @Override
    public <D> FluidResource with(DataComponentType<D> type, @Nullable D data) {
        if (isEmpty()) {
            return this;
        }
        var stack = inner.copy();
        stack.set(type, data);
        return new FluidResource(stack);
    }

    public <D> FluidResource with(Supplier<? extends DataComponentType<D>> type, @Nullable D data) {
        return with(type.get(), data);
    }

    public FluidResource without(DataComponentType<?> type) {
        if (isEmpty()) {
            return this;
        }
        var stack = inner.copy();
        stack.remove(type);
        return new FluidResource(stack);
    }

    public FluidResource without(Supplier<? extends DataComponentType<?>> type) {
        return without(type.get());
    }

    @Override
    public DataComponentMap getComponents() {
        return inner.getComponents();
    }

    @Override
    public DataComponentPatch getComponentsPatch() {
        return inner.getComponentsPatch();
    }

    public FluidStack toStack(int amount) {
        return inner.copyWithAmount(amount);
    }

    public boolean isComponentsPatchEmpty() {
        return getComponentsPatch().isEmpty();
    }

    public boolean is(Fluid fluid) {
        return getFluid() == fluid;
    }

    public boolean is(TagKey<Fluid> tag) {
        return inner.is(tag);
    }

    public boolean is(FluidType fluidType) {
        return getFluidType() == fluidType;
    }

    public boolean matches(FluidStack stack) {
        return FluidStack.isSameFluidSameComponents(inner, stack);
    }

    public boolean matches(@Nullable FluidStackTemplate template) {
        return template == null ? isEmpty() : matches(template.create());
    }

    public boolean test(Predicate<FluidStack> predicate) {
        return predicate.test(inner);
    }

    public Component getHoverName() {
        return inner.getHoverName();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof FluidResource other && FluidStack.isSameFluidSameComponents(inner, other.inner);
    }

    @Override
    public int hashCode() {
        return FluidStack.hashFluidAndComponents(inner);
    }

    @Override
    public String toString() {
        return "FluidResource[" + inner.getFluid() + "]";
    }
}

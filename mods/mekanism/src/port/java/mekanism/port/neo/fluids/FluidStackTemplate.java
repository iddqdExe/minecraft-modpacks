package mekanism.port.neo.fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Неизменяемый образец жидкости (тип, количество в mB, компоненты), например результат рецепта. */
public record FluidStackTemplate(Holder<Fluid> fluid, int amount, DataComponentPatch components) implements FluidInstance {
    public static final MapCodec<FluidStackTemplate> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("id").forGetter(FluidStackTemplate::fluid),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStackTemplate::amount),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStackTemplate::components)
    ).apply(instance, FluidStackTemplate::new));
    public static final Codec<FluidStackTemplate> CODEC = Codec.withAlternative(MAP_CODEC.codec(),
            BuiltInRegistries.FLUID.holderByNameCodec(), fluid -> new FluidStackTemplate(fluid, FluidType.BUCKET_VOLUME));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStackTemplate> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderRegistry(Registries.FLUID), FluidStackTemplate::fluid,
            ByteBufCodecs.VAR_INT, FluidStackTemplate::amount,
            DataComponentPatch.STREAM_CODEC, FluidStackTemplate::components,
            FluidStackTemplate::new);

    public FluidStackTemplate(Holder<Fluid> fluid, int amount) {
        this(fluid, amount, DataComponentPatch.EMPTY);
    }

    public FluidStackTemplate(Fluid fluid, int amount, DataComponentPatch components) {
        this(fluid.builtInRegistryHolder(), amount, components);
    }

    public FluidStackTemplate(Fluid fluid, int amount) {
        this(fluid.builtInRegistryHolder(), amount);
    }

    public static FluidStackTemplate fromNonEmptyStack(FluidStack stack) {
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("Empty stack");
        }
        return new FluidStackTemplate(stack.typeHolder(), stack.getAmount(), stack.getComponentsPatch());
    }

    public FluidStackTemplate withAmount(int amount) {
        return new FluidStackTemplate(fluid, amount, components);
    }

    public FluidStack create() {
        return new FluidStack(fluid, amount, components);
    }

    public FluidStack apply(DataComponentPatch additionalPatch) {
        return apply(amount, additionalPatch);
    }

    public FluidStack apply(int amount, DataComponentPatch additionalPatch) {
        var stack = new FluidStack(fluid, amount, components);
        stack.applyComponents(additionalPatch);
        return stack;
    }

    public Holder<Fluid> typeHolder() {
        return fluid;
    }

    @Nullable
    public <T> T get(DataComponentType<? extends T> type) {
        return create().get(type);
    }

    public static Codec<FluidStackTemplate> fixedAmountCodec(int amount) {
        return BuiltInRegistries.FLUID.holderByNameCodec().xmap(fluid -> new FluidStackTemplate(fluid, amount), FluidStackTemplate::fluid);
    }
}

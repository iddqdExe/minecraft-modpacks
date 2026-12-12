package rearth.oritech.port.neo.fluids.crafting;

import com.mojang.serialization.Codec;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import rearth.oritech.port.neo.fluids.FluidStack;

/**
 * Жидкий ингредиент по набору жидкостей, как FluidIngredient NeoForge 26.1 в простом виде:
 * JSON — id жидкости, "#тег" или список.
 */
public record FluidIngredient(HolderSet<Fluid> values) implements Predicate<FluidStack> {
    public static final Codec<FluidIngredient> CODEC = RegistryCodecs.holderSet(Registries.FLUID).xmap(FluidIngredient::new, FluidIngredient::values);
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidIngredient> STREAM_CODEC = ByteBufCodecs.holderSet(Registries.FLUID).map(FluidIngredient::new, FluidIngredient::values);

    public static FluidIngredient of(Fluid... fluids) {
        return new FluidIngredient(HolderSet.direct(Fluid::builtInRegistryHolder, fluids));
    }

    @Override
    public boolean test(FluidStack stack) {
        return !stack.isEmpty() && values.contains(stack.typeHolder());
    }

    public Stream<Holder<Fluid>> fluids() {
        return values.stream();
    }

    public boolean isEmpty() {
        return values.size() == 0;
    }
}

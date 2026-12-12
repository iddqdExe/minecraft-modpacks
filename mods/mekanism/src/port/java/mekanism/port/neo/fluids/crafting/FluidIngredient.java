package mekanism.port.neo.fluids.crafting;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.material.Fluid;
import mekanism.port.neo.fluids.FluidStack;
import mekanism.port.neo.fluids.FluidStackTemplate;
import mekanism.port.neo.fluids.FluidType;
import mekanism.port.neo.fluids.crafting.display.FluidStackSlotDisplay;

/** Набор жидкостей в виде тега или списка ID. Для фильтра по компонентам сохраняем также предикат. */
public sealed interface FluidIngredient extends Predicate<FluidStack> permits SimpleFluidIngredient, DataComponentFluidIngredient, CompoundFluidIngredient {
    Codec<DataComponentFluidIngredient> COMPONENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.holderSet(Registries.FLUID).fieldOf("fluids").forGetter(DataComponentFluidIngredient::fluidSet),
            DataComponentExactPredicate.CODEC.fieldOf("components").forGetter(DataComponentFluidIngredient::components),
            Codec.BOOL.optionalFieldOf("strict", false).forGetter(DataComponentFluidIngredient::strict)
    ).apply(instance, DataComponentFluidIngredient::new));
    Codec<FluidIngredient> LEAF_CODEC = Codec.either(RegistryCodecs.holderSet(Registries.FLUID), COMPONENT_CODEC)
            .xmap(FluidIngredient::unpack, FluidIngredient::pack);
    Codec<FluidIngredient> CODEC = Codec.recursive("mekanism:fluid_ingredient", child ->
            Codec.either(LEAF_CODEC, child.listOf(1, 1024).fieldOf("children").codec())
                    .xmap(FluidIngredient::unpackChildren, FluidIngredient::packChildren));
    StreamCodec<RegistryFriendlyByteBuf, FluidIngredient> LEAF_STREAM_CODEC = ByteBufCodecs.either(
            ByteBufCodecs.holderSet(Registries.FLUID),
            StreamCodec.composite(ByteBufCodecs.holderSet(Registries.FLUID), DataComponentFluidIngredient::fluidSet,
                    DataComponentExactPredicate.STREAM_CODEC, DataComponentFluidIngredient::components,
                    ByteBufCodecs.BOOL, DataComponentFluidIngredient::strict, DataComponentFluidIngredient::new))
            .map(FluidIngredient::unpack, FluidIngredient::pack);
    StreamCodec<RegistryFriendlyByteBuf, FluidIngredient> STREAM_CODEC = StreamCodec.recursive(child ->
            ByteBufCodecs.either(LEAF_STREAM_CODEC, child.apply(ByteBufCodecs.list(1024)))
                    .map(FluidIngredient::unpackChildren, FluidIngredient::packChildren));

    private Either<FluidIngredient, List<FluidIngredient>> packChildren() {
        return this instanceof CompoundFluidIngredient group ? Either.right(group.children()) : Either.left(this);
    }

    private static FluidIngredient unpackChildren(Either<FluidIngredient, List<FluidIngredient>> source) {
        return source.map(value -> value, CompoundFluidIngredient::new);
    }

    private Either<HolderSet<Fluid>, DataComponentFluidIngredient> pack() {
        return this instanceof DataComponentFluidIngredient data ? Either.right(data) : Either.left(fluidSet());
    }

    private static FluidIngredient unpack(Either<HolderSet<Fluid>, DataComponentFluidIngredient> source) {
        return source.map(SimpleFluidIngredient::new, value -> value);
    }

    static FluidIngredient of(Fluid... fluids) {
        return of(HolderSet.direct(Fluid::builtInRegistryHolder, fluids));
    }

    static FluidIngredient of(HolderSet<Fluid> fluids) {
        return new SimpleFluidIngredient(fluids);
    }

    HolderSet<Fluid> fluidSet();

    @Override
    default boolean test(FluidStack stack) {
        return !stack.isEmpty() && fluidSet().contains(stack.typeHolder());
    }

    default List<Holder<Fluid>> fluids() {
        return fluidSet().stream().toList();
    }

    default boolean isEmpty() {
        return fluidSet().size() == 0;
    }

    default SlotDisplay display() {
        var patch = this instanceof DataComponentFluidIngredient data ? data.components().asPatch() : DataComponentPatch.EMPTY;
        var views = fluidSet().stream().<SlotDisplay>map(fluid ->
                new FluidStackSlotDisplay(new FluidStackTemplate(fluid, FluidType.BUCKET_VOLUME, patch))).toList();
        return views.size() == 1 ? views.getFirst() : new SlotDisplay.Composite(views);
    }
}

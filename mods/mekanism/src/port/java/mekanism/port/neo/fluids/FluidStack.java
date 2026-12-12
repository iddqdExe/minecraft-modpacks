package mekanism.port.neo.fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * Изменяемая «стопка» жидкости в mB, как FluidStack NeoForge. Формат JSON тот же
 * ({@code {"id": ..., "amount": ..., "components": ...}}), поэтому рецепты оригинала читаются без правок.
 */
public final class FluidStack implements DataComponentHolder, FluidInstance {
    public static final FluidStack EMPTY = new FluidStack(null, 0, PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, DataComponentPatch.EMPTY));

    private static final Codec<Holder<Fluid>> FLUID_HOLDER_CODEC = BuiltInRegistries.FLUID.holderByNameCodec()
            .validate(holder -> holder.is(Fluids.EMPTY.builtInRegistryHolder()) ? DataResult.error(() -> "Fluid must not be minecraft:empty") : DataResult.success(holder));
    private static final StreamCodec<RegistryFriendlyByteBuf, Holder<Fluid>> FLUID_HOLDER_STREAM_CODEC = ByteBufCodecs.holderRegistry(Registries.FLUID);

    public static final MapCodec<FluidStack> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FLUID_HOLDER_CODEC.fieldOf("id").forGetter(FluidStack::typeHolder),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStack::getAmount),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStack::getComponentsPatch)
    ).apply(instance, FluidStack::new));
    public static final Codec<FluidStack> CODEC = MAP_CODEC.codec();
    public static final Codec<FluidStack> OPTIONAL_CODEC = ExtraCodecs.optionalEmptyMap(CODEC)
            .xmap(optional -> optional.orElse(EMPTY), stack -> stack.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(stack));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> OPTIONAL_STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FluidStack decode(RegistryFriendlyByteBuf buf) {
            int amount = buf.readVarInt();
            if (amount <= 0) {
                return EMPTY;
            }
            var holder = FLUID_HOLDER_STREAM_CODEC.decode(buf);
            var patch = DataComponentPatch.STREAM_CODEC.decode(buf);
            return new FluidStack(holder, amount, patch);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FluidStack stack) {
            if (stack.isEmpty()) {
                buf.writeVarInt(0);
                return;
            }
            buf.writeVarInt(stack.getAmount());
            FLUID_HOLDER_STREAM_CODEC.encode(buf, stack.typeHolder());
            DataComponentPatch.STREAM_CODEC.encode(buf, stack.getComponentsPatch());
        }
    };
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FluidStack decode(RegistryFriendlyByteBuf buf) {
            var stack = OPTIONAL_STREAM_CODEC.decode(buf);
            if (stack.isEmpty()) {
                throw new io.netty.handler.codec.DecoderException("Empty FluidStack not allowed");
            }
            return stack;
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FluidStack stack) {
            if (stack.isEmpty()) {
                throw new io.netty.handler.codec.EncoderException("Empty FluidStack not allowed");
            }
            OPTIONAL_STREAM_CODEC.encode(buf, stack);
        }
    };

    /** Кодек жидкости без поля amount: количество задаётся снаружи. */
    public static Codec<FluidStack> fixedAmountCodec(int amount) {
        return RecordCodecBuilder.create(instance -> instance.group(
                FLUID_HOLDER_CODEC.fieldOf("id").forGetter(FluidStack::typeHolder),
                DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStack::getComponentsPatch)
        ).apply(instance, (holder, patch) -> new FluidStack(holder, amount, patch)));
    }

    @Nullable
    private final Fluid fluid;
    private int amount;
    private final PatchedDataComponentMap components;

    public FluidStack(Fluid fluid, int amount) {
        this(fluid.builtInRegistryHolder(), amount, DataComponentPatch.EMPTY);
    }

    public FluidStack(Fluid fluid, int amount, DataComponentPatch patch) {
        this(fluid.builtInRegistryHolder(), amount, patch);
    }

    public FluidStack(Holder<Fluid> fluid, int amount) {
        this(fluid, amount, DataComponentPatch.EMPTY);
    }

    public FluidStack(Holder<Fluid> fluid, int amount, DataComponentPatch patch) {
        this(fluid.value(), amount, PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, patch));
    }

    private FluidStack(@Nullable Fluid fluid, int amount, PatchedDataComponentMap components) {
        this.fluid = fluid;
        this.amount = amount;
        this.components = components;
    }

    public boolean isEmpty() {
        return this == EMPTY || fluid == null || fluid == Fluids.EMPTY || amount <= 0;
    }

    public Fluid getFluid() {
        return isEmpty() ? Fluids.EMPTY : fluid;
    }

    public Holder<Fluid> typeHolder() {
        return getFluid().builtInRegistryHolder();
    }

    public FluidType getFluidType() {
        return FluidType.of(getFluid());
    }

    public boolean is(Fluid other) {
        return getFluid() == other;
    }

    public boolean is(TagKey<Fluid> tag) {
        return typeHolder().is(tag);
    }

    public boolean is(Holder<Fluid> holder) {
        return getFluid() == holder.value();
    }

    public boolean is(FluidType type) {
        return getFluidType() == type;
    }

    public int amount() {
        return getAmount();
    }

    public boolean is(java.util.function.Predicate<Holder<Fluid>> predicate) {
        return predicate.test(typeHolder());
    }

    public FluidStack transmuteCopy(Fluid newFluid) {
        return transmuteCopy(newFluid, getAmount());
    }

    public FluidStack transmuteCopy(Fluid newFluid, int newAmount) {
        if (newAmount <= 0) {
            return EMPTY;
        }
        return new FluidStack(newFluid.builtInRegistryHolder(), newAmount, getComponentsPatch());
    }

    public String getDescriptionId() {
        return getFluidType().getDescriptionId(this);
    }

    public int getAmount() {
        return isEmpty() ? 0 : amount;
    }

    public void setAmount(int amount) {
        if (this == EMPTY) {
            throw new UnsupportedOperationException("Cannot modify the empty FluidStack");
        }
        this.amount = amount;
    }

    public void grow(int addedAmount) {
        setAmount(amount + addedAmount);
    }

    public void shrink(int removedAmount) {
        setAmount(amount - removedAmount);
    }

    public void limitSize(int maxAmount) {
        if (!isEmpty() && amount > maxAmount) {
            setAmount(maxAmount);
        }
    }

    public FluidStack copy() {
        return isEmpty() ? EMPTY : new FluidStack(fluid, amount, components.copy());
    }

    public FluidStack copyWithAmount(int newAmount) {
        if (isEmpty() || newAmount <= 0) {
            return EMPTY;
        }
        var copy = copy();
        copy.setAmount(newAmount);
        return copy;
    }

    public FluidStack copyAndClear() {
        var copy = copy();
        if (!isEmpty()) {
            setAmount(0);
        }
        return copy;
    }

    public FluidStack split(int splitAmount) {
        int taken = Math.min(splitAmount, getAmount());
        var result = copyWithAmount(taken);
        if (taken > 0) {
            shrink(taken);
        }
        return result;
    }

    @Override
    public DataComponentMap getComponents() {
        return isEmpty() ? DataComponentMap.EMPTY : components;
    }

    public DataComponentPatch getComponentsPatch() {
        return isEmpty() ? DataComponentPatch.EMPTY : components.asPatch();
    }

    public boolean isComponentsPatchEmpty() {
        return getComponentsPatch().isEmpty();
    }

    @Nullable
    public <T> T set(DataComponentType<T> type, @Nullable T value) {
        return components.set(type, value);
    }

    @Nullable
    public <T> T remove(DataComponentType<? extends T> type) {
        return components.remove(type);
    }

    public void applyComponents(DataComponentPatch patch) {
        components.applyPatch(patch);
    }

    public Component getHoverName() {
        return getFluidType().getDescription(this);
    }

    public List<Component> getTooltipLines(Item.TooltipContext context, @Nullable Player player, TooltipFlag flag) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(getHoverName());
        for (var entry : getComponents()) {
            if (entry.value() instanceof TooltipProvider provider) {
                provider.addToTooltip(context, tooltip::add, flag, getComponents());
            }
        }
        if (flag.isAdvanced()) {
            tooltip.add(Component.literal(BuiltInRegistries.FLUID.getKey(getFluid()).toString()).withStyle(ChatFormatting.DARK_GRAY));
        }
        return tooltip;
    }

    public static boolean isSameFluid(FluidStack first, FluidStack second) {
        return first.getFluid() == second.getFluid();
    }

    public static boolean isSameFluidSameComponents(FluidStack first, FluidStack second) {
        return isSameFluid(first, second) && Objects.equals(first.getComponents(), second.getComponents());
    }

    public static boolean matches(FluidStack first, FluidStack second) {
        if (first == second) {
            return true;
        }
        return first.getAmount() == second.getAmount() && isSameFluidSameComponents(first, second);
    }

    public static int hashFluidAndComponents(@Nullable FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        return 31 * stack.getFluid().hashCode() + stack.getComponents().hashCode();
    }

    @Override
    public String toString() {
        return getAmount() + " " + BuiltInRegistries.FLUID.getKey(getFluid());
    }

}

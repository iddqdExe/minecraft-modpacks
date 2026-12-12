package mekanism.port.neo.fluids.crafting.display;

import java.util.stream.Stream;
import mekanism.port.neo.fluids.FluidStackTemplate;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** Запись книги рецептов с количеством жидкости в mB и исходными компонентами. */
public record FluidStackSlotDisplay(FluidStackTemplate stack) implements SlotDisplay {
    private static final Type<FluidStackSlotDisplay> TYPE = new Type<>(
            FluidStackTemplate.CODEC.fieldOf("stack").xmap(FluidStackSlotDisplay::new, FluidStackSlotDisplay::stack),
            FluidStackTemplate.STREAM_CODEC.map(FluidStackSlotDisplay::new, FluidStackSlotDisplay::stack));

    public static void register() {
        Registry.register(BuiltInRegistries.SLOT_DISPLAY, Identifier.parse("mekanism:fluid_stack"), TYPE);
    }

    @Override
    public Type<FluidStackSlotDisplay> type() {
        return TYPE;
    }

    @Override
    public <T> Stream<T> resolve(ContextMap context, DisplayContentsFactory<T> factory) {
        return factory instanceof ForFluidStacks<T> fluids ? Stream.of(fluids.forStack(stack.create())) : Stream.empty();
    }
}

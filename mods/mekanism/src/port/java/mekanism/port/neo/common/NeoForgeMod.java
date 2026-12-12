package mekanism.port.neo.common;

import mekanism.port.neo.fluids.FluidType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.EmptyItemFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.EmptyFluid;
import net.minecraft.world.level.material.Fluid;

/** Типы воды и лавы, атрибуты снаряжения и неразмещаемое молоко из ведра. */
public final class NeoForgeMod {
    public static final Holder<FluidType> WATER_TYPE = Holder.direct(FluidType.WATER);
    public static final Holder<FluidType> LAVA_TYPE = Holder.direct(FluidType.LAVA);
    public static final Holder<Attribute> SWIM_SPEED = attribute("swim_speed", 1, 1024);
    public static final Holder<Attribute> CREATIVE_FLIGHT = attribute("creative_flight", 0, 1);
    public static final Holder<Attribute> GLIDING_FLIGHT = attribute("gliding_flight", 0, 1);
    public static final Fluid MILK = new EmptyFluid() {
        @Override public Item getBucket() { return Items.MILK_BUCKET; }
        @Override protected boolean isEmpty() { return false; }
    };
    private static boolean milkEnabled;

    private NeoForgeMod() {}

    static {
        FabricDefaultAttributeRegistry.MODIFY.register(context -> {
            context.modifyAll((type, builder) -> builder.add(SWIM_SPEED));
            context.modify(EntityTypes.PLAYER, (type, builder) -> builder.add(CREATIVE_FLIGHT).add(GLIDING_FLIGHT));
        });
    }

    private static Holder<Attribute> attribute(String path, double value, double max) {
        var id = Identifier.fromNamespaceAndPath("mekanism", path);
        return Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, id,
                new RangedAttribute(id.toLanguageKey("attribute"), value, 0, max).setSyncable(true));
    }

    public static void enableMilkFluid() {
        if (milkEnabled) return;
        milkEnabled = true;
        Registry.register(BuiltInRegistries.FLUID, Identifier.fromNamespaceAndPath("mekanism", "milk"), MILK);
        FluidType.bind(MILK, new FluidType(FluidType.Properties.create().descriptionId("item.minecraft.milk_bucket")));
        FluidStorage.combinedItemApiProvider(Items.MILK_BUCKET).register(context ->
                new FullItemFluidStorage(context, Items.BUCKET, FluidVariant.of(MILK), FluidConstants.BUCKET));
        FluidStorage.combinedItemApiProvider(Items.BUCKET).register(context ->
                new EmptyItemFluidStorage(context, Items.MILK_BUCKET, MILK, FluidConstants.BUCKET));
    }
}

package mekanism;

import com.mojang.serialization.Codec;
import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.chemical.ChemicalStack;
import mekanism.machine.InfuserBlock;
import mekanism.machine.InfuserBlockEntity;
import mekanism.menu.InfuserMenu;
import mekanism.recipe.MekRecipes;
import mekanism.transfer.ChemicalStorage;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import team.reborn.energy.api.EnergyStorage;

public final class Mekanism implements ModInitializer {
    public static final String INFUSER_ID = "metallurgic_infuser";
    public static InfuserBlock INFUSER;
    public static BlockEntityType<InfuserBlockEntity> INFUSER_TYPE;
    public static MenuType<InfuserMenu> MENU;
    public static DataComponentType<Long> ENERGY;
    public static DataComponentType<ChemicalStack> CHEMICALS;
    public static DataComponentType<List<Integer>> SIDE_CONFIG;
    private static ModConfigSpec.IntValue usage;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("mekanism", path);
    }

    public static int energyPerTick() { return usage.getAsInt(); }

    private static <T> DataComponentType<T> component(String name, Codec<T> codec) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id(name),
                DataComponentType.<T>builder().persistent(codec).build());
    }

    private static BlockBehaviour.Properties properties(String name) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name)));
    }

    private static Item item(String name, Block block) {
        var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
        Item item = block == null ? new Item(properties) : new BlockItem(block, properties.useBlockDescriptionPrefix());
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    @Override
    public void onInitialize() {
        var config = new ModConfigSpec.Builder();
        usage = config.defineInRange("metallurgicInfuser", 5, 0, Integer.MAX_VALUE);
        ConfigRegistry.INSTANCE.register("mekanism", ModConfig.Type.SERVER, config.build(), "mekanism-usage.toml");

        ENERGY = component("energy", net.minecraft.util.ExtraCodecs.NON_NEGATIVE_LONG);
        CHEMICALS = component("chemicals", ChemicalStack.CODEC);
        SIDE_CONFIG = component("side_config", Codec.INT.listOf(20, 20));

        INFUSER = Registry.register(BuiltInRegistries.BLOCK, id(INFUSER_ID),
                new InfuserBlock(properties(INFUSER_ID).sound(SoundType.METAL).strength(3.5F, 16F)
                        .requiresCorrectToolForDrops().noOcclusion()));
        List<Item> items = new ArrayList<>();
        items.add(item(INFUSER_ID, INFUSER));
        for (String name : List.of("block_bio_fuel", "block_charcoal")) {
            Block block = Registry.register(BuiltInRegistries.BLOCK, id(name), new Block(properties(name).strength(3)));
            items.add(item(name, block));
        }
        for (String name : List.of("ingot_osmium", "ingot_bronze", "ingot_steel", "dust_coal", "dust_charcoal",
                "dust_copper", "dust_diamond", "dust_gold", "dust_iron", "dust_obsidian", "dust_refined_obsidian",
                "dust_tin", "dust_steel", "dust_bronze", "dust_netherite", "alloy_infused", "alloy_reinforced",
                "alloy_atomic", "basic_control_circuit", "advanced_control_circuit", "elite_control_circuit",
                "ultimate_control_circuit", "enriched_iron", "enriched_carbon", "enriched_diamond", "enriched_gold",
                "enriched_redstone", "enriched_tin", "enriched_refined_obsidian", "bio_fuel")) {
            items.add(item(name, null));
        }
        INFUSER_TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(INFUSER_ID),
                FabricBlockEntityTypeBuilder.create(InfuserBlockEntity::new, INFUSER).build());
        MENU = Registry.register(BuiltInRegistries.MENU, id(INFUSER_ID), InfuserMenu.createType());
        MekRecipes.register();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), FabricCreativeModeTab.builder()
                .title(Component.literal("Mekanism")).icon(() -> new ItemStack(INFUSER))
                .displayItems((parameters, output) -> items.forEach(item -> output.accept(item))).build());

        ItemStorage.SIDED.registerForBlockEntity(InfuserBlockEntity::items, INFUSER_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(InfuserBlockEntity::power, INFUSER_TYPE);
        ChemicalStorage.SIDED.registerForBlockEntity(InfuserBlockEntity::chemicals, INFUSER_TYPE);
    }
}

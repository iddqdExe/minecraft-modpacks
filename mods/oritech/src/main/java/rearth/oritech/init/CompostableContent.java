package rearth.oritech.init;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Порт: компостируемость предметов. В NeoForge — карта данных data/neoforge/data_maps/item/compostables.json,
 * в 26.3 — компонент COMPOSTABLE с ванильными наборами шансов (0.3 → low, 0.65 → medium, 1.0 → always_add_one).
 */
public final class CompostableContent {
    private CompostableContent() {
    }

    public static void register() {
        DefaultItemComponentEvents.MODIFY.register(context -> {
            compostable(context, ItemContent.BANANA.get(), ContextIntProviders.COMPOSTABLE_MEDIUM);
            compostable(context, ItemContent.BIOMASS.get(), ContextIntProviders.COMPOSTABLE_LOW);
            compostable(context, BlockContent.BIOMASS.get().asItem(), ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE);
            compostable(context, ItemContent.PACKED_WHEAT.get(), ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE);
        });
    }

    private static void compostable(DefaultItemComponentEvents.ModifyContext context, Item item, ResourceKey<ContextIntProvider> chance) {
        context.modify(item, components -> components.set(DataComponents.COMPOSTABLE, new Compostable(chance)));
    }
}

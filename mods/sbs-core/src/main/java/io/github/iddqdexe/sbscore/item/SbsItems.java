package io.github.iddqdexe.sbscore.item;

import io.github.iddqdexe.sbscore.SbsCore;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Предметы сборки.
 *
 * <p>Алмазная пыль: дробильные колёса Create превращают в неё алмазную руду, спекание над перегретой горелкой
 * ифрита — в алмаз (рецепты — в датапаке {@code sbs-core}). Своя пыль нужна, потому что у Create её нет.
 * Пыль лежит в тегах {@code c:dusts/diamond} и {@code c:dusts} — их понимают машины техники.
 */
public final class SbsItems {
	public static final Item DIAMOND_DUST = register("diamond_dust");

	private SbsItems() {
	}

	/** Вызывается из {@link SbsCore#onInitialize()}: загружает класс и кладёт пыль во вкладку «Ингредиенты». */
	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
				.register(output -> output.insertAfter(Items.DIAMOND, DIAMOND_DUST));
	}

	private static Item register(String name) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SbsCore.MOD_ID, name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)));
	}
}

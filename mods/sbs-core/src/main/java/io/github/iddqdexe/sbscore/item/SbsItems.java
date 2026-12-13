package io.github.iddqdexe.sbscore.item;

import io.github.iddqdexe.sbscore.SbsCore;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DamageResistant;

/**
 * Предметы сборки.
 *
 * <p>Алмазная пыль: дробильные колёса Create превращают в неё алмазную руду, спекание над перегретой горелкой
 * ифрита — в алмаз (рецепты — в датапаке {@code sbs-core}). Своя пыль нужна, потому что у Create её нет.
 * Пыль лежит в тегах {@code c:dusts/diamond} и {@code c:dusts} — их понимают машины техники.
 *
 * <p>Пыль и алмазная руда огнестойкие. Вентилятор Create над лавой сжигает всё, у чего нет рецепта печи
 * и нет огнестойкости, а рецептов печей у них в сборке нет: без этого обычная линия «бур или дробилка → лава»
 * молча уничтожала бы руду и пыль.
 */
public final class SbsItems {
	public static final Item DIAMOND_DUST = register("diamond_dust", new Item.Properties().fireResistant());

	/** Алмазная руда как предмет: огнестойкая, см. описание класса. */
	private static final List<Item> FIRE_RESISTANT_ORES = List.of(Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE);

	private SbsItems() {
	}

	/**
	 * Вызывается из {@link SbsCore#onInitialize()}: загружает класс, кладёт пыль во вкладку «Ингредиенты»
	 * и делает алмазную руду огнестойкой.
	 */
	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
				.register(output -> output.insertAfter(Items.DIAMOND, DIAMOND_DUST));
		DefaultItemComponentEvents.MODIFY.register(EarlyGear::modify);
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(FIRE_RESISTANT_ORES,
				(builder, lookup, item) -> builder.set(DataComponents.DAMAGE_RESISTANT,
						new DamageResistant(lookup.getOrThrow(DamageTypeTags.IS_FIRE)))));
	}

	private static Item register(String name, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SbsCore.MOD_ID, name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
	}
}

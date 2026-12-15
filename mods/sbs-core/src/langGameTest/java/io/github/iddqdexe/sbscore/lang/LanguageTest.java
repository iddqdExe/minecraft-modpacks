package io.github.iddqdexe.sbscore.lang;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.resources.language.I18n;
import org.slf4j.LoggerFactory;

@SuppressWarnings("UnstableApiUsage")
public class LanguageTest implements FabricClientGameTest {
	private final List<String> errors = new ArrayList<>();
	private int checked;

	@Override
	public void runTest(ClientGameTestContext context) {
		// Без самих модов проверка дала бы ложный успех на словарях одного SBS Core.
		var loader = FabricLoader.getInstance();
		var metadata = loader.getModContainer("sbs_core").orElseThrow().getMetadata();
		for (var mod : metadata.getCustomValue("fabric:resource_load_order").getAsObject().get("before").getAsArray()) {
			if (!loader.isModLoaded(mod.getAsString())) errors.add("Нет мода " + mod.getAsString());
		}
		// На первом такте меню Aetherium предлагает сменить бэкенд. Короткий тест
		// должен вернуться в главное меню, не меняя настройки и не перезапуская игру.
		context.waitTick();
		if (context.computeOnClient(c -> c.gui.screen() instanceof ConfirmScreen screen
				&& screen.getTitle().getString().equals(I18n.get("aetherium.vulkan.switch.title")))) {
			context.clickScreenButton("aetherium.vulkan.switch.no");
		}
		context.runOnClient(client -> {
			var languages = client.getLanguageManager();
			languages.setSelected("ru_ru");
			languages.onResourceManagerReload(client.getResourceManager());
			checkDictionaries();
		});
		if (!errors.isEmpty()) throw new AssertionError(String.join("\n", errors));
		LoggerFactory.getLogger(LanguageTest.class).info("Проверено ключей I18n: {}", checked);
		if (Boolean.getBoolean("sbs.langShots")) LanguageScreens.capture(context);
	}

	private void checkDictionaries() {
		check("item.sbs_core.diamond_dust", "Алмазная пыль");
		check("hint.sbs_core.requires_axe", "Нужен топор");
		check("hint.sbs_core.enderite", "Эндеритовую руду можно хранить уже сейчас. Переплавка откроется для всех после первой победы над драконом Края.");
		check("navigation.sbs_core.fortress", "Крепость Незера");
		check("navigation.sbs_core.outpost", "Аванпост разбойников");
		check("item.corerpg_quests.quest_book", "Книга заданий");
		check("item.corerpg_quests.smart_filter", "Умный фильтр");

		check("item.smithing_progression.copper_smithing_hammer", "Медный кузнечный молот");
		check("item.smithing_progression.whetstone", "Точильный брусок");
		check("item.minecraft.wooden_shovel", "Кремнёвая лопата");
		check("item.unbreakable_smithing.copper_armor_template", "Шаблон медной брони");
		check("item.unbreakable_smithing.iron_tool_template", "Шаблон железных инструментов");
		check("item.primity.buckler", "Баклер");
		check("item.primity.fire_starter", "Огниво Primity");
		check("tag.item.ignity.igniters", "Средства розжига");
		check("tag.item.ignity.self_igniting_fuel", "Самовоспламеняющееся топливо");
		check("structure.dnt.bogged_camp", "Лагерь болотников");
		check("item.dnt.filled_map.any_tavern", "Карта таверны");
		check("block.assortedchests.chest_copper", "Медный сундук");
		check("assortedchests.container.chest_diamond", "Алмазный сундук");
		check("item.assortedlevelupgrades.level_upgrade_gold", "Золотое улучшение уровня");
		check("manual.assortedstorage.chapter.level_upgrades", "Улучшения уровня");
		check("assortedlib.info.locked", "Заперто");
		check("item.assortedlib.instruction_manual", "Руководство");
		check("jade.unavailable", "Недоступно");
		check("jade.villagerRestock.ready", "Можно пополнить запасы");
		check("jei.tooltip.config.open.quick", "Нажмите, чтобы открыть меню быстрых настроек JEI.");
		check("jei.alias.panda.spawn.egg", "под угрозой исчезновения");
		check("create.generic.daytime.am", "до полудня");
		check("create.gui.stock_keeper.jei_sync.none", "Без синхронизации");
		check("command.flywheel.limit_updates.get.on", "Ограничение частоты обновлений включено");
		check("command.flywheel.use_light_directions.get.off", "Направление света не учитывается");
		check("key.category.ponder.binding", "Ponder");
		check("ponder.ui.subject", "Тема этой сцены");
		check("block.stellarity.phantom_item_frame", "Призрачная рамка");
		check("block.stellarity.pixie_in_a_jar", "Пикси в банке");
		check("filled_map.mvs.cathedral_map", "Карта собора");
		check("advancements.mvs.duck.title", "Что за кряк?");
		check("block.endrem.custom_eye.portal_not_built_well", "Портал построен неправильно");
		check("item.endrem.cold_eye", "Ледяное Око");
		check("item.enderitemod.enderite_spear", "Эндеритовое копьё");
		check("item.enderitemod.enderite_horse_armor", "Эндеритовая конская броня");
		check("polymorph_plus.tutorial.select", "Нажмите на результат, чтобы сменить рецепт.");
		check("polymorph_plus.tutorial.conflict", "Рецепты совпадают! Нажмите на стрелку, чтобы выбрать.");
		check("tag.block.c.bars.copper", "Медные прутья");
		check("tag.item.c.ores.iron", "Железные руды");

		check("block.aether_ii.amber_hourglass", "Янтарные часы");
		check("block.aether_ii.amberoot_deposit", "Бревно с вкраплениями янтаря");
		check("entity.aether_ii.slider", "Слайдер");
		check("nitrogen_internals.patreon.tier.arkenzus", "Аркензус");
		check("gui.nitrogen_internals.boss.message.far", "Войдите в зал босса, чтобы взаимодействовать с ним.");
		check("cumulus_menus.menu_title.minecraft", "Меню Minecraft");
		check("config.cumulus_menus.client.menu.active_menu", "Активное меню");
		check("block.powah.deepslate_uraninite_ore", "Глубинносланцевая уранинитовая руда");
		check("block.powah.furnator_basic", "Углегенератор (Основной)");
		check("block.mekanism.qio_dashboard", "Панель QIO");
		check("container.mekanism.qio_dashboard", "Панель QIO");
		check("tag.item.c.storage_blocks.steel", "Блоки для хранения стали");
		check("alias.mekanismgenerators.gbg.ethene", "Генератор на этене");
		check("constants.mekanismgenerators.mod_name", "Модуль Mekanism: Generators");
		check("block.oritech.assembler", "Сборщик");
		check("advancements.oritech.assembler.description", "Получите сборщик и начните собирать детали. Всё складывается!");
		check("block.oritech.tree_cutter", "Станок для рубки");
		check("item.oritech.jetpack", "Реактивный ранец");
		check("tooltip.oritech.enderic_railgun.status.begin", "Режим добычи: ");
		check("item.oritech.nickel_ingot", "Слиток никеля");
	}

	private void check(String key, String expected) {
		String actual = I18n.get(key);
		checked++;
		if (!expected.equals(actual)) errors.add(key + " ≠ " + expected + " (" + actual + ")");
	}
}

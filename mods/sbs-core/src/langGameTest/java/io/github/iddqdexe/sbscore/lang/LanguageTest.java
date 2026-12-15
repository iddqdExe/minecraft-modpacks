package io.github.iddqdexe.sbscore.lang;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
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
		// В dev-среде после проверки подписей Jade игра может снять дополнительный набор Punchy.
		// Вернём его до проверки языка, чтобы меню работало с теми же ресурсами, что в сборке.
		var reload = context.computeOnClient(c -> c.getResourcePackRepository().addPack("punchy:punchy")
				? c.reloadResourcePacks() : null);
		if (reload != null) {
			context.waitFor(c -> reload.isDone() && c.gui.overlay() == null);
			reload.join();
		}
		context.runOnClient(client -> {
			if (!client.getResourcePackRepository().getSelectedIds().contains("punchy:punchy")) {
				errors.add("Не загружен набор ресурсов Punchy");
			}
			var languages = client.getLanguageManager();
			languages.setSelected("ru_ru");
			languages.onResourceManagerReload(client.getResourceManager());
			checkDictionaries();
			checkSettings();
			checkJeiPriority(client.getResourceManager());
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

	private void checkSettings() {
		// В ru_ru этих модов лежат английские копии. Проверяем результат общей загрузки.
		check("config.entity_texture_features.optifine.variant_gap.title", "Шаг нумерации правил до 9");
		check("entity_model_features.config.animate_once", "Один расчёт анимации на сущность");
		check("option.modmenu.sorting.ascending", "А–Я");
		check("config.terralith.option.skylands", "Небесные земли");
		check("biome.terralith.deep_warm_ocean", "Глубокий тёплый океан");
		check("aetherium.settings.page.hud.title", "Интерфейс");
		check("aetherium.settings.sys.gpu.name", "Видеокарта");

		// У этих ключей нет русского текста в исходных модах.
		check("config.entity_texture_features.settings_button_loc.title", "Положение кнопки настроек");
		check("entity_model_features.config.sulfur_cube_block", "Анимация блока в серном кубе");
		check("option.modmenu.sorting.has_update", "Есть обновление");
		check("punchy.menu.row.general.hand_editor", "Редактор поз");
		check("punchy.menu.tab.blacklist.short", "Список");
		check("sodium.options.pages.quality", "Качество");
		check("sodium.options.use_fog_occlusion.name", "Отсечение в тумане");
		check("config.tectonic.option.underground_rivers", "Подземные реки");
		check("preset.tectonic.overkill", "Перебор");
		check("config.apollib.done", "Сохранить");
		check("config.reliable_remover.option.remove_mob_equipment", "Удалять из снаряжения мобов");
		check("config.reliable_recipes.ignored_tags", "Игнорируемые теги");
		check("lambdynlights.option.chunk_rebuild_scheduler", "Пересборка чанков");
		check("config.dynamic_fps.battery_critical_level", "Критический уровень заряда");
		check("text.autoconfig.appleskin.option.showFoodExhaustionHudUnderlay.@Tooltip",
				"Показывает полосу истощения на фоне шкалы голода.");
		check("text.nea.tab.lantern", "Фонари");
		check("mezz_config.config.fileWatcher", "Отслеживание файлов");
		check("moogs_structures.config.universal_frequency", "Общая частота");
		check("text.entityculling.solidLeaves", "Непрозрачная листва");
		check("text.trender.style", "Стиль интерфейса");
		check("text.config.primity.option.no_tree_punch", "Топор для брёвен");
		check("config.jade.plugin_minecraft.pet_armor", "Броня питомца");
		check("jei.config.client.quickMenu", "Быстрое меню JEI");
		check("option.enderitemod.restart.tools.spear_config", "Настройки эндеритового копья");
		check("text.fabric-mod-protocol-v1.mismatched_versions.title", "Несовпадение версий модов");
		check("fabric-registry-sync-v0.missing-entries.title", "В мире отсутствуют данные!");
		check("fabric-data-attachment-api-v1.unknown-target.target-type.chunk", "Чанк");
		check("cristellib.placementCategoryTitle", "Размещение структур");
		check("betteradvancements.remaining", "Осталось: 3", 3);
		check("globalpacks.source.global", "[Глобальный] TLR", "TLR");
		check("modmenu.descriptionTranslation.placeholder-api", "<white>Простой API для модов</> с "
				+ "<rb sat:0.8>удобным</> форматированием и <i>универсальными подстановками</>!");
		check("configuration.mekanism.client.last_window_positions.recipe_book.button", "Изменить положение");
		check("configuration.mekanism.client.hud.color.warning.tooltip", "Цвет предупреждений в интерфейсе MekaSuit (RGB).");
		check("configuration.mekanism.client.hud.mekasuit.energy_bar", "Полоса энергии MekaSuit");
		check("configuration.mekanism.client.last_window_positions.crafting0.button", "Изменить положение");
		check("configuration.mekanismgenerators.capacity.advanced_solar_generator.energy", "Продв. солнечная панель");
		check("configuration.mekanismgenerators.gear.meka_suit.charge_rate.geothermal", "Зарядка от тепла");
		check("configuration.mekanismgenerators.server.fission.meltdowns.radius", "Радиус взрыва");
		check("configuration.mekanismgenerators.server.turbine.button", "Настроить турбину");
		check("mekanismgenerators.configuration.title", "Настройки Mekanism: Генераторы");
		check("mekanismgenerators.configuration.section.mekanism.generators.toml.title", "Mekanism: Генераторы — общие настройки");
		check("neoforge.configuration.uitext.title.client", "Mekanism — настройки клиента", "Mekanism");

		// Обозначения клавиш и единицы оставлены самим модам.
		check("jei.key.combo.shift", "SHIFT + A", "A");
		check("jei.key.shift", "SHIFT");
		check("modifier.cloth-config.ctrl", "Ctrl + A", "A");
		check("info.lollipop.fe.pet.tick", "20 FE/t", 20);
	}

	// В сборке у jei.key.* нет замен. Проверяем спорный порядок пакетов на отдельном
	// словаре в памяти, не подменяя клавиши в рабочем языке и на снимках.
	private static void checkJeiPriority(ResourceManager resources) {
		var path = Identifier.fromNamespaceAndPath("jei", "lang/ru_ru.json");
		var stack = resources.getResourceStack(path);
		var jei = stack.stream().filter(r -> r.sourcePackId().equals("jei")).findFirst().orElseThrow();
		var core = stack.stream().filter(r -> r.sourcePackId().equals("sbs_core")).findFirst().orElseThrow();
		var bytes = "{\"jei.key.shift\":\"Проверка SBS Core\"}".getBytes(StandardCharsets.UTF_8);
		var probe = new Resource(core.source(), () -> new ByteArrayInputStream(bytes));
		try (var test = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, List.of()) {
			@Override public Set<String> getNamespaces() { return Set.of("jei"); }
			@Override public List<Resource> getResourceStack(Identifier id) {
				return id.equals(path) ? List.of(probe, jei) : List.of();
			}
		}) {
			var language = ClientLanguage.loadFrom(test, List.of("ru_ru"), false);
			if (!language.getOrDefault("jei.key.shift").equals("Проверка SBS Core")) {
				throw new AssertionError("Словарь JEI перекрыл контрольную строку SBS Core");
			}
		}
	}

	private void check(String key, String expected, Object... args) {
		String actual = I18n.get(key, args);
		checked++;
		if (!expected.equals(actual)) errors.add(key + " ≠ " + expected + " (" + actual + ")");
	}
}

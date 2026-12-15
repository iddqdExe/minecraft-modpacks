package io.github.iddqdexe.sbscore.lang;

import com.terraformersmc.modmenu.gui.ModsScreen;
import com.terraformersmc.modmenu.gui.widget.ModListWidget;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.common.Internal;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.OptionPage;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.slf4j.LoggerFactory;
import punchy.client.tuning.TuningWorkbenchScreen;
import traben.tconfig.gui.TConfigEntryListWidget;
import traben.tconfig.gui.entries.TConfigEntryCategory;

@SuppressWarnings("UnstableApiUsage")
final class LanguageScreens {
	private LanguageScreens() {}

	static void capture(ClientGameTestContext context) {
		captureSettings(context);
		context.getInput().resizeWindow(1280, 800);
		try (var world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksDownload();
			world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.CREATIVE);
				String[] items = {"smithing_progression:clay_kiln", "aether_ii:amber_hourglass",
						"oritech:assembler", "mekanism:qio_dashboard", "powah:furnator_basic", "oritech:jetpack",
						"smithing_progression:whetstone", "aether_ii:zanite_helmet", "oritech:tree_cutter"};
				for (int i = 0; i < items.length; i++) {
					var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(items[i]));
					player.getInventory().setItem(i, new ItemStack(item));
				}
			});
			context.waitFor(c -> c.player.isCreative() && !c.player.getInventory().getItem(8).isEmpty());
			context.waitTicks(12);
			context.runOnClient(c -> {
				c.gui.toastManager().clear();
				c.gui.hud.getChat().clearMessages(false);
				c.gui.setScreen(new CreativeModeInventoryScreen(c.player, c.level.enabledFeatures(), false));
			});
			context.waitForScreen(CreativeModeInventoryScreen.class);
			context.waitTicks(5);
			hover(context, 0);
			context.takeScreenshot("tlr-smithing");
			hover(context, 1);
			context.takeScreenshot("tlr-aether");
			context.runOnClient(c -> {
				var jei = Internal.getJeiRuntime();
				var recipe = jei.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT,
						VanillaTypes.ITEM_STACK, c.player.getInventory().getItem(2));
				jei.getGuiRuntime().getRecipesGui().show(recipe);
			});
			context.waitTicks(5);
			var output = context.computeOnClient(c -> {
				var gui = Internal.getJeiRuntime().getGuiRuntime().getRecipesGui();
				if (!gui.isOpen() || gui.getVisibleRecipeLayouts().isEmpty()) {
					throw new AssertionError("Не открылся рецепт сборщика в JEI");
				}
				var rect = gui.getVisibleRecipeLayouts().getFirst().getRect();
				// Ячейка результата в правой части рецепта верстака.
				return new int[]{rect.getX() + rect.getWidth() - 12, rect.getY() + rect.getHeight() / 2};
			});
			point(context, output[0], output[1]);
			context.takeScreenshot("tlr-jei");
			context.setScreen(() -> null);

			// Короткие имя и ID помещаются рядом с переключателем руки. Дождёмся,
			// пока над панелью быстрого доступа исчезнет название выбранного предмета.
			context.getInput().resizeWindow(1600, 900);
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
					.getInventory().setItem(0, new ItemStack(Items.EGG)));
			context.waitFor(c -> c.player.getMainHandItem().is(Items.EGG));
			context.waitTicks(45);
			context.setScreen(TuningWorkbenchScreen::new);
			context.waitForScreen(TuningWorkbenchScreen.class);
			captureMenu(context, "punchy-editor");
			context.setScreen(() -> null);
		}
	}

	private static void captureSettings(ClientGameTestContext context) {
		context.getInput().resizeWindow(1600, 900);
		var title = context.computeOnClient(c -> c.gui.screen());
		context.runOnClient(c -> {
			var page = ConfigManager.CONFIG.getModOptions().stream()
					.flatMap(mod -> mod.pages().stream())
					.filter(p -> p.name().getString().equals(I18n.get("sodium.options.pages.quality")))
					.map(OptionPage.class::cast).findFirst().orElseThrow();
			c.gui.setScreen(VideoSettingsScreen.createScreen(title, page));
		});
		context.waitForScreen(VideoSettingsScreen.class);
		captureMenu(context, "sodium");

		var mods = context.computeOnClient(c -> new ModsScreen(title));
		context.setScreen(() -> mods);
		context.waitForScreen(ModsScreen.class);
		context.clickScreenButton("modmenu.toggleFilterOptions");
		context.runOnClient(c -> {
			var list = mods.children().stream().filter(ModListWidget.class::isInstance)
					.map(ModListWidget.class::cast).findFirst().orElseThrow();
			var mekanism = list.children().stream().filter(entry -> entry.getMod().getId().equals("mekanism"))
					.findFirst().orElseThrow();
			list.select(mekanism);
			list.ensureVisible(mekanism);
		});
		captureMenu(context, "modmenu");
		for (String id : new String[]{"mekanism", "mekanismgenerators", "tectonic", "reliable_remover",
				"punchy", "entity_texture_features"}) {
			boolean opened = context.computeOnClient(c -> {
				boolean available = mods.getModHasConfigScreen(id);
				mods.safelyOpenConfigScreen(id);
				if (mods.modScreenErrors.containsKey(id)) {
					throw new AssertionError("Ошибка экрана " + id, mods.modScreenErrors.get(id));
				}
				LoggerFactory.getLogger(LanguageScreens.class).info("Mod Menu для {}: кнопка {}, экран {}",
						id, available, c.gui.screen().getClass().getName());
				return c.gui.screen() != mods;
			});
			if (opened) {
				captureMenu(context, id);
				if (id.equals("entity_texture_features")) captureModels(context);
				context.setScreen(() -> mods);
			} else if (!id.equals("mekanism") && !id.equals("mekanismgenerators")) {
				throw new AssertionError("Нет экрана настроек " + id);
			}
		}
		context.setScreen(() -> title);
	}

	// Раздел EMF открывается из списка ETF, поэтому ищем его среди категорий.
	private static void captureModels(ClientGameTestContext context) {
		context.runOnClient(c -> {
			String name = I18n.get("config.entity_features.models_main");
			var models = c.gui.screen().children().stream()
					.filter(TConfigEntryListWidget.class::isInstance).map(TConfigEntryListWidget.class::cast)
					.flatMap(list -> list.children().stream())
					.filter(TConfigEntryCategory.class::isInstance).map(TConfigEntryCategory.class::cast)
					.filter(e -> e.getText().getString().equals(name)).findFirst().orElseThrow();
			c.gui.setScreen(models.getScreen());
		});
		captureMenu(context, "entity_model_features");
	}

	private static void captureMenu(ClientGameTestContext context, String name) {
		point(context, 1, 1);
		// В фоновом окне анимация появления вкладки Punchy занимает больше тактов.
		context.waitTicks(name.equals("punchy") ? 60 : 10);
		context.runOnClient(c -> c.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot("tlr-" + name);
	}

	private static void hover(ClientGameTestContext context, int index) {
		var xy = context.computeOnClient(c -> {
			var screen = (CreativeModeInventoryScreen) c.gui.screen();
			var slots = screen.getMenu().slots;
			var slot = slots.get(slots.size() - 9 + index);
			// Размер фона творческого инвентаря 26.3.
			return new int[]{(screen.width - 195) / 2 + slot.x + 8, (screen.height - 136) / 2 + slot.y + 8};
		});
		point(context, xy[0], xy[1]);
	}

	private static void point(ClientGameTestContext context, int x, int y) {
		var xy = context.computeOnClient(c -> {
			var window = c.getWindow();
			var screen = c.gui.screen();
			return new double[]{(double) x * window.getScreenWidth() / screen.width,
					(double) y * window.getScreenHeight() / screen.height};
		});
		context.getInput().setCursorPos(xy[0], xy[1]);
		context.waitTicks(3);
		context.runOnClient(c -> c.gui.toastManager().clear());
		context.waitTick();
	}
}

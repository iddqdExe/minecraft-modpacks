package io.github.iddqdexe.sbscore.lang;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.common.Internal;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

@SuppressWarnings("UnstableApiUsage")
final class LanguageScreens {
	private LanguageScreens() {}

	static void capture(ClientGameTestContext context) {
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
		}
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

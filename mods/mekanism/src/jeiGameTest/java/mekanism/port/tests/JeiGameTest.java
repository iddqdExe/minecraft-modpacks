package mekanism.port.tests;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import mekanism.client.gui.machine.GuiMetallurgicInfuser;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.machine.TileEntityMetallurgicInfuser;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.LevelResource;

import static mekanism.port.tests.JeiIndex.require;

public final class JeiGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var server = context.worldBuilder().createServer(); var connection = server.connect()) {
            connection.waitForChunksDownload();
            context.waitFor(c -> JeiTestPlugin.runtime != null);
            context.runOnClient(client -> {
                var index = new JeiIndex(JeiTestPlugin.runtime);
                index.checkCategories(client);
                index.checkLine();
                index.checkBoiler(10);
                require(!hasLateRecipe(), "Лишний рецепт до перезагрузки");
            });
            // Вместе с поздним рецептом меняем теплоёмкость теплоносителя в серверном наборе данных.
            var coolant = server.computeOnServer(s -> s.getWorldPath(LevelResource.DATAPACK_DIR))
                    .resolve("late_recipe/data/mekanism/data_maps/mekanism/chemical/chemical_attribute_heated_coolant.json");
            try {
                Files.createDirectories(coolant.getParent());
                Files.writeString(coolant, """
                        {"values":{"mekanism:superheated_sodium":{"cool_variant":"mekanism:sodium","thermal_enthalpy":10.0}}}
                        """);
                try {
                    LateRecipe.check(context, server, connection);
                } finally {
                    Files.deleteIfExists(coolant);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            context.waitFor(c -> JeiTestPlugin.runtime != null && hasLateRecipe());
            context.runOnClient(client -> {
                new JeiIndex(JeiTestPlugin.runtime).checkLine();
                new JeiIndex(JeiTestPlugin.runtime).checkBoiler(5);
                client.gui.toastManager().clear();
                System.out.println("JEI: fixture:late_crushing появился в поиске после /reload");
            });
            for (String name : JeiIndex.CATEGORIES) {
                context.runOnClient(c -> {
                    var jei = JeiTestPlugin.runtime;
                    var type = new JeiIndex(jei).category(name).getRecipeType();
                    jei.getGuiRuntime().getRecipesGui().showTypes(List.of(type));
                });
                context.waitTicks(3);
                context.runOnClient(c -> {
                    var gui = JeiTestPlugin.runtime.getGuiRuntime().getRecipesGui();
                    require(gui.isOpen() && gui.getSelectedRecipeCategory().orElseThrow().getRecipeType().getUid().getPath().equals(name)
                            && !gui.getVisibleRecipeLayouts().isEmpty(), "Нет страницы " + name);
                });
                context.takeScreenshot(name);
            }
            context.runOnClient(c -> c.gui.screen().onClose());
            context.waitTicks(2);
            transfer(context, server, connection);
            System.out.println("JEI: все проверки завершены");
        }
    }

    private static boolean hasLateRecipe() {
        var type = new JeiIndex(JeiTestPlugin.runtime).category("crushing").getRecipeType();
        return JeiTestPlugin.runtime.getRecipeManager().createRecipeLookup(type).get()
                .anyMatch(r -> r instanceof RecipeHolder<?> h && h.id().identifier().equals(Identifier.parse("fixture:late_crushing")));
    }

    private static void transfer(ClientGameTestContext context, TestDedicatedServerContext server, TestDedicatedServerConnection connection) {
        var block = MekanismBlocks.METALLURGIC_INFUSER.value();
        var pos = server.computeOnServer(s -> connection.getServerPlayer().blockPosition().offset(0, 0, 2));
        server.runOnServer(s -> {
            connection.getServerLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            connection.getServerPlayer().getInventory().setItem(9, new ItemStack(Items.COPPER_INGOT, 2));
        });
        context.waitFor(c -> c.level.getBlockState(pos).is(block));
        server.runOnServer(s -> {
            var level = connection.getServerLevel();
            var tile = (TileEntityMetallurgicInfuser) level.getBlockEntity(pos);
            require(tile.openGui(level, connection.getServerPlayer()).consumesAction(), "Не открылся наполнитель");
        });
        context.waitForScreen(GuiMetallurgicInfuser.class);
        context.waitFor(c -> c.player.getInventory().getItem(9).getCount() == 2);
        context.runOnClient(c -> {
            var jei = JeiTestPlugin.runtime;
            var gui = (GuiMetallurgicInfuser) c.gui.screen();
            var layout = new JeiIndex(jei).layout(JeiIndex.INFUSER, JeiIndex.ALLOY);
            var manager = jei.getRecipeTransferManager();
            require(manager.getRecipeTransferHandler(gui.getMenu(), layout.getRecipeCategory()).isPresent(), "Нет переноса в наполнитель");
            require(manager.transferRecipe(gui, layout, c.player, false, false).isPresent(), "Разрешён перенос без реагента");
        });
        server.runOnServer(s -> {
            var tile = (TileEntityMetallurgicInfuser) connection.getServerLevel().getBlockEntity(pos);
            tile.getInventorySlots().getFirst().setContents(ItemResource.of(new ItemStack(Items.REDSTONE)), 1, null);
        });
        context.waitFor(c -> ((TileEntityMetallurgicInfuser) c.level.getBlockEntity(pos)).infusionTank.amountAsInt() == 10);
        var parent = context.computeOnClient(c -> (GuiMetallurgicInfuser) c.gui.screen());
        context.runOnClient(c -> {
            var jei = JeiTestPlugin.runtime;
            var layout = new JeiIndex(jei).layout(JeiIndex.INFUSER, JeiIndex.ALLOY);
            jei.getGuiRuntime().getRecipesGui().showTypes(List.of(layout.getRecipeCategory().getRecipeType()));
            require(parent.switchingToRecipeViewer, "Потерян переход из машины в JEI");
        });
        context.waitTicks(3);
        context.takeScreenshot("infuser-transfer");
        context.runOnClient(c -> {
            var jei = JeiTestPlugin.runtime;
            var layout = new JeiIndex(jei).layout(JeiIndex.INFUSER, JeiIndex.ALLOY);
            var manager = jei.getRecipeTransferManager();
            require(manager.transferRecipe(parent, layout, c.player, false, false).isEmpty(), "Пробная перекладка");
            require(c.player.getInventory().getItem(9).getCount() == 2, "Симуляция изменила инвентарь");
            require(manager.transferRecipe(parent, layout, c.player, false, true).isEmpty(), "Перекладка меди");
        });
        connection.waitForServerboundPackets();
        server.runOnServer(s -> {
            var tile = (TileEntityMetallurgicInfuser) connection.getServerLevel().getBlockEntity(pos);
            require(ItemStack.matches(new ItemStack(Items.COPPER_INGOT), tile.getInventorySlots().get(1).asItemStack()), "Нет меди в машине");
            require(ItemStack.matches(new ItemStack(Items.COPPER_INGOT), connection.getServerPlayer().getInventory().getItem(9)), "Баланс меди");
            require(tile.infusionTank.amountAsInt() == 10, "Потерян реагент");
        });
        context.waitFor(c -> c.player.getInventory().getItem(9).getCount() == 1);
        context.runOnClient(c -> {
            if (JeiTestPlugin.runtime.getGuiRuntime().getRecipesGui().isOpen()) c.gui.screen().onClose();
            require(c.gui.screen() == parent && c.player.containerMenu == parent.getMenu(), "Не вернулись в меню");
        });
        context.waitTicks(3);
        context.takeScreenshot("transferred");
        context.runOnClient(c -> c.player.closeContainer());
        connection.waitForServerboundPackets();
    }
}

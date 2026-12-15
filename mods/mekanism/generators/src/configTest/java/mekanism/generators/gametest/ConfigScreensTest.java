package mekanism.generators.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.terraformersmc.modmenu.gui.ModsScreen;
import java.util.List;
import mekanism.common.Mekanism;
import mekanism.generators.common.MekanismGenerators;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.I18n;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen;

@SuppressWarnings("UnstableApiUsage")
public final class ConfigScreensTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var title = context.computeOnClient(client -> {
            var languages = client.getLanguageManager();
            languages.setSelected("ru_ru");
            languages.onResourceManagerReload(client.getResourceManager());
            return client.gui.screen();
        });
        var mods = context.computeOnClient(client -> new ModsScreen(title));
        context.setScreen(() -> mods);
        context.waitForScreen(ModsScreen.class);
        var ids = List.of(Mekanism.MODID, MekanismGenerators.MODID);
        var missing = context.computeOnClient(client -> ids.stream().filter(id -> !mods.getModHasConfigScreen(id)).toList());
        if (!missing.isEmpty()) throw new AssertionError("Нет кнопки настроек " + missing);
        for (String id : ids) {
            context.runOnClient(client -> {
                mods.safelyOpenConfigScreen(id);
                if (!(client.gui.screen() instanceof ConfigurationScreen screen) || mods.modScreenErrors.containsKey(id)) {
                    throw new AssertionError("Не открылись настройки " + id, mods.modScreenErrors.get(id));
                }
                // Вне мира у ядра доступны только Common, Client и Startup. У Generators все файлы серверные.
                boolean core = id.equals(Mekanism.MODID);
                var sections = buttons(screen);
                long active = sections.stream().filter(b -> b.active).count();
                if (sections.size() != (core ? 9 : 3) || active != (core ? 3 : 0)) {
                    throw new AssertionError(id + " в главном меню, доступны разделы " + active + "/" + sections.size());
                }
                if (!core) checkGenerators(screen, sections);
            });
            capture(context, id);
            if (id.equals(Mekanism.MODID)) {
                context.runOnClient(client -> {
                    String label = I18n.get("neoforge.configuration.uitext.section", "Настройки клиента");
                    var button = buttons(client.gui.screen()).stream()
                            .filter(b -> b.active && b.getMessage().getString().equals(label)).findFirst().orElseThrow();
                    button.onPress(new KeyEvent(InputConstants.KEY_RETURN, InputConstants.KEYCODE_RETURN, 0));
                });
                context.waitForScreen(ConfigurationSectionScreen.class);
                capture(context, "mekanism-client");
                context.runOnClient(client -> client.gui.screen().onClose());
            }
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitForScreen(ModsScreen.class);
        }
        context.setScreen(() -> title);
    }

    private static void checkGenerators(ConfigurationScreen screen, List<Button> sections) {
        String title = screen.getTitle().getString();
        if (!title.equals("Настройки Mekanism: Генераторы")) {
            throw new AssertionError("Неверный заголовок Generators: " + title);
        }
        var labels = sections.stream().map(button -> button.getMessage().getString()).toList();
        for (String name : List.of("Общие настройки", "Настройки снаряжения", "Настройки хранилищ")) {
            if (!labels.contains(I18n.get("neoforge.configuration.uitext.section", name))) {
                throw new AssertionError("Нет раздела «" + name + "» среди " + labels);
            }
        }
    }

    private static List<Button> buttons(Screen screen) {
        return screen.children().stream().filter(OptionsList.class::isInstance).map(ContainerEventHandler.class::cast)
                .flatMap(list -> list.children().stream()).map(ContainerEventHandler.class::cast)
                .flatMap(row -> row.children().stream())
                .filter(Button.class::isInstance).map(Button.class::cast).toList();
    }

    private static void capture(ClientGameTestContext context, String name) {
        context.getInput().setCursorPos(1, 1);
        context.waitTicks(5);
        context.takeScreenshot(name);
    }
}

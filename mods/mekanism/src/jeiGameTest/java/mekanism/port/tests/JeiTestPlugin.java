package mekanism.port.tests;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;

// Проверяем интеграцию через публичный API соседнего плагина.
public final class JeiTestPlugin implements IModPlugin {
    static volatile IJeiRuntime runtime;

    @Override public Identifier getPluginUid() {
        return Identifier.parse("mekanism_jei_test:observer");
    }

    @Override public void onRuntimeAvailable(IJeiRuntime current) {
        runtime = current;
    }

    @Override public void onRuntimeUnavailable() {
        runtime = null;
    }
}

package mekanism.client.key;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import mekanism.client.gui.GuiRadialSelector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public class RadialConflictContext implements KeyMappingContext {

    public static final RadialConflictContext INSTANCE = new RadialConflictContext();

    private RadialConflictContext() {
    }

    public boolean isActive() {
        return isActive(Minecraft.getInstance());
    }

    @Override
    public boolean isActive(Minecraft client) {
        Screen screen = client.gui.screen();
        return screen == null || screen instanceof GuiRadialSelector;
    }

    @Override
    public boolean conflicts(KeyMappingContext other) {
        return other == KeyMappingContext.IN_GAME || other == KeyMappingContext.IN_SCREEN || /*other == KeyMappingContext.IN_SCREEN_AND_IN_GAME ||*/ other == this;
    }

    //TODO: https://github.com/neoforged/NeoForge/pull/3331 ??
    /*@Override
    public boolean requiresExactKeyModifierNone() {
        return Minecraft.getInstance().gui.screen() instanceof GuiRadialSelector;
    }*/
}
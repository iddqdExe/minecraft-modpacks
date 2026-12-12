package mekanism.client;

import mekanism.Mekanism;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public final class MekanismClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(Mekanism.MENU, InfuserScreen::new);
    }
}

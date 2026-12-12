package mekanism.client.key;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.sdl.SDLMouse;

public class MekKeyHandler {

    private MekKeyHandler() {
    }

    public static boolean isKeyPressed(KeyMapping keyBinding) {
        return keyBinding.isDown() || KeyMappingContext.of(keyBinding).isActive(net.minecraft.client.Minecraft.getInstance())
              && isKeyDown(keyBinding);
    }

    private static boolean isKeyDown(KeyMapping keyBinding) {
        InputConstants.Key key = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(keyBinding);
        int keyCode = key.getValue();
        if (keyCode != InputConstants.UNKNOWN.getValue()) {
            try {
                if (key.getType() == InputConstants.Type.KEYBOARD) {
                    return InputConstants.isKeyDown(keyCode);
                } else if (key.getType() == InputConstants.Type.MOUSE) {
                    int mouseState = SDLMouse.SDL_GetMouseState(null, null) & SDL_BUTTON_MASK(keyCode);
                    return mouseState != 0;
                }
            } catch (Exception _) {
            }
        }
        return false;
    }

    ///Copied from [SDLMouse#SDL_BUTTON_MASK(int)]
    private static int SDL_BUTTON_MASK(int x) {
        return 1 << (x - 1);
    }

    public static boolean isRadialPressed() {
        return isKeyPressed(MekanismKeyHandler.handModeSwitchKey);
    }
}

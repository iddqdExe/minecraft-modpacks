package rearth.oritech.port.mc;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jspecify.annotations.Nullable;

/**
 * Порт: замена расширений NeoForge для {@link GuiGraphicsExtractor}
 * ({@code submitGuiElementRenderState}, {@code submitPictureInPictureRenderState}, {@code peekScissorStack}).
 * В ванили 26.3 те же действия выполняются через публичные поля {@code guiRenderState} и {@code scissorStack}.
 */
public final class GuiGraphicsHelper {

    private GuiGraphicsHelper() {
    }

    /** Аналог NeoForge {@code GuiGraphics#submitGuiElementRenderState}: элемент в текущий слой GUI. */
    public static void submitGuiElement(GuiGraphicsExtractor graphics, GuiElementRenderState state) {
        graphics.guiRenderState.addGuiElement(state);
    }

    /** Аналог NeoForge {@code GuiGraphics#submitPictureInPictureRenderState}: состояние PiP для своего рендерера. */
    public static void submitPictureInPicture(GuiGraphicsExtractor graphics, PictureInPictureRenderState state) {
        graphics.guiRenderState.addPicturesInPictureState(state);
    }

    /** Аналог NeoForge {@code GuiGraphics#peekScissorStack}: текущая область обрезки или {@code null}. */
    public static @Nullable ScreenRectangle peekScissor(GuiGraphicsExtractor graphics) {
        return graphics.scissorStack.peek();
    }
}

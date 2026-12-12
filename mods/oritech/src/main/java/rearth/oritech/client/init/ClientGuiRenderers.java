package rearth.oritech.client.init;

import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import rearth.oritech.client.ui.render.BlockPreviewPipRenderer;
import rearth.oritech.client.ui.render.LargeItemPipRenderer;

public final class ClientGuiRenderers {

    private ClientGuiRenderers() {
    }

    // Порт: NeoForge RegisterPictureInPictureRenderersEvent -> Fabric PictureInPictureRendererRegistry.
    // Класс состояния Fabric берёт из getRenderStateClass() рендерера. Регистрировать нужно до создания GuiRenderer,
    // то есть из клиентской инициализации мода (OritechClient), иначе Fabric бросит IllegalStateException.
    public static void register() {
        PictureInPictureRendererRegistry.register(context -> new BlockPreviewPipRenderer());
        PictureInPictureRendererRegistry.register(context -> new LargeItemPipRenderer());
    }
}

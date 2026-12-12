package mekanism.port.core.client;

import mekanism.client.render.RenderTickHandler;
import mekanism.common.lib.effect.BoltEffect;

/** Вход из обработчика пакета в очередь рендера мира. */
public final class Lightning {
    private Lightning() {}

    public static void renderBolt(Object renderer, BoltEffect bolt, long gameTime) {
        RenderTickHandler.renderBolt(renderer, bolt, gameTime);
    }

    static void reset() {
        RenderTickHandler.clearQueued();
        mekanism.client.render.tileentity.RenderSPS.clearBoltRenderers();
    }
}

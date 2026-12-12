package mekanism.port.core.client;

import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.lib.effect.BoltRenderer;
import mekanism.common.lib.effect.BoltEffect;

/** Очередь молний вынесена из RenderTickHandler до переноса его прохода рендера. */
public final class Lightning {
    private Lightning() {}

    private static BoltRenderer bolts = new BoltRenderer();

    public static void renderBolt(Object renderer, BoltEffect bolt, long gameTime) {
        bolts.update(renderer, bolt, gameTime, MekanismRenderer.getPartialTick());
    }

    static void reset() { bolts = new BoltRenderer(); }
}

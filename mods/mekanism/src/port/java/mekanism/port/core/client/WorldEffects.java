package mekanism.port.core.client;

import mekanism.client.particle.JetpackFlameParticle;
import mekanism.client.particle.JetpackSmokeParticle;
import mekanism.client.particle.LaserParticle;
import mekanism.client.particle.LaserParticleGroup;
import mekanism.client.particle.RadiationParticle;
import mekanism.client.particle.ScubaBubbleParticle;
import mekanism.client.render.RenderTickHandler;
import mekanism.client.render.entity.FlameModel;
import mekanism.client.render.entity.RenderFlame;
import mekanism.client.render.entity.RenderRobit;
import mekanism.client.render.lib.effect.BillboardingEffectFeatureRenderer;
import mekanism.client.render.lib.effect.BoltFeatureRenderer;
import mekanism.client.render.lib.effect.LaserFeatureRenderer;
import mekanism.common.registries.MekanismEntityTypes;
import mekanism.common.registries.MekanismParticleTypes;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleGroupRegistry;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.FeatureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

final class WorldEffects {
    private WorldEffects() {}

    static void register() {
        EntityRendererRegistry.register(MekanismEntityTypes.ROBIT.get(), RenderRobit::new);
        EntityRendererRegistry.register(MekanismEntityTypes.FLAME.get(), RenderFlame::new);
        ModelLayerRegistry.registerModelLayer(FlameModel.FLAME_LAYER, FlameModel::createLayerDefinition);
        FeatureRendererRegistry.register(BillboardingEffectFeatureRenderer.TYPE, BillboardingEffectFeatureRenderer::new);
        FeatureRendererRegistry.register(BoltFeatureRenderer.TYPE, BoltFeatureRenderer::new);
        FeatureRendererRegistry.register(LaserFeatureRenderer.TYPE, LaserFeatureRenderer::new);
        ParticleGroupRegistry.register(LaserParticleGroup.TYPE, LaserParticleGroup::new);
        var particles = ParticleProviderRegistry.getInstance();
        particles.register(MekanismParticleTypes.LASER.get(), LaserParticle.Factory::new);
        particles.register(MekanismParticleTypes.JETPACK_FLAME.get(), JetpackFlameParticle.Factory::new);
        particles.register(MekanismParticleTypes.JETPACK_SMOKE.get(), JetpackSmokeParticle.Factory::new);
        particles.register(MekanismParticleTypes.SCUBA_BUBBLE.get(), ScubaBubbleParticle.Factory::new);
        particles.register(MekanismParticleTypes.RADIATION.get(), RadiationParticle.Factory::new);
        var handler = new RenderTickHandler();
        OutlineFrame.register(handler);
        ClientTickEvents.END_CLIENT_TICK.register(handler::tickEnd);
        LevelRenderEvents.COLLECT_SUBMITS.register(handler::submitCustomGeometry);
    }
}

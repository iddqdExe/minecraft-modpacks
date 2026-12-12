package com.aetherteam.aetherii.client.event.listeners;

import net.minecraft.client.renderer.fog.FogData;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.client.renderer.level.HolyIslesSkyboxRenderer;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDimensions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;

public class DimensionClientListener {
    private static Float modifiedNearDistance = null;
    private static Float modifiedFarDistance = null;

    public static void adjustFog(Camera camera, FogData fog) {
        float nearDistance = fog.environmentalStart;
        float farDistance = fog.environmentalEnd;

        if (camera.entity().level() instanceof ClientLevel clientLevel && clientLevel.getBiome(camera.blockPosition()).is(AetherIITags.Biomes.THE_AETHER)) {
            Holder<Biome> biome = clientLevel.getBiome(camera.blockPosition());
            FogType fluidState = camera.getFluidInCamera();
            if (fluidState == FogType.NONE) {
                if (modifiedNearDistance == null) {
                    modifiedNearDistance = nearDistance;
                }
                if (modifiedFarDistance == null) {
                    modifiedFarDistance = farDistance;
                }

                float nearDistanceGoal = farDistance / 20.0F;
                float farDistanceGoal = farDistance;

                if (biome.is(AetherIITags.Biomes.ARCTIC)) {
                    nearDistanceGoal = farDistance / 20.0F;
                    farDistanceGoal = farDistance / 5.0F;
                } else if (biome.is(AetherIITags.Biomes.MAGNETIC_FOG)) {
                    nearDistanceGoal = farDistance / 80.0F;
                    farDistanceGoal = farDistance / 5.0F;
                } else if (biome.is(AetherIITags.Biomes.IRRADIATED)) {
                    nearDistanceGoal = farDistance / 60.0F;
                    farDistanceGoal = farDistance / 7.5F;
                }

                if (clientLevel.isRaining()) {
                    nearDistanceGoal = -15.0F;
                }
                if (clientLevel.isThundering()) {
                    nearDistanceGoal = -30.0F;
                }

                modifiedNearDistance = Mth.lerp(0.05F, modifiedNearDistance, nearDistanceGoal);
                modifiedFarDistance = Mth.lerp(0.05F, modifiedFarDistance, farDistanceGoal);

                fog.environmentalStart = modifiedNearDistance;
                fog.environmentalEnd = modifiedFarDistance;
            } else {
                modifiedNearDistance = null;
                modifiedFarDistance = null;
            }
        }
    }

    public static void adjustFogColor(Camera camera, ClientLevel level, int renderDistance, float partialTick, FogData fog) {
        if (level.dimensionTypeRegistration().is(AetherIIDimensions.AETHER_HOLY_ISLES_DIMENSION_TYPE) && camera.getFluidInCamera() == FogType.NONE) {
            int color = adjustHeightBasedFogColors(level, camera, camera.getFluidInCamera(), getBaseFogColor(level, camera, renderDistance, partialTick));
            fog.color.set(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), fog.color.w);
        }
    }

    private static final HolyIslesSkyboxRenderer SKY = new HolyIslesSkyboxRenderer();

    public static int getBaseFogColor(ClientLevel level, Camera camera, int chunks, float partial) {
        var probe = camera.attributeProbe();
        var view = camera.isPanoramicMode() ? camera.panoramicForwards() : camera.forwardVector();
        int haze = ARGB.colorFromVector3f(probe.getValue(EnvironmentAttributes.FOG_COLOR, partial));
        int sky = ARGB.colorFromVector3f(probe.getValue(EnvironmentAttributes.SKY_COLOR, partial));
        float angle = probe.getValue(EnvironmentAttributes.SUN_ANGLE, partial);
        float limit = probe.getValue(EnvironmentAttributes.SKY_FOG_END_DISTANCE, partial);
        return blend(haze, sky, timeOfDay(level.getDefaultClockTime()), angle, view.x(), chunks, limit,
                level.getRainLevel(partial), level.getThunderLevel(partial));
    }

    static int blend(int haze, int sky, float time, float sunAngle, float viewX, int chunks,
                     float fogEnd, float rain, float thunder) {
        float facing = Mth.sin(sunAngle * Mth.DEG_TO_RAD) > 0 ? -viewX : viewX;
        if (chunks >= 4 && facing > 0 && SKY.isSunriseOrSunset(time)) {
            int glow = SKY.getSunriseOrSunsetColor(time);
            float strength = facing * ARGB.alphaFloat(glow);
            if (strength > 0) haze = ARGB.srgbLerp(strength, haze, ARGB.opaque(glow));
        }
        // Гроза затемняет уже округлённый цвет дождевого неба.
        if (rain > 0) {
            float redGreen = 1 - rain / 2;
            sky = ARGB.scaleRGB(sky, redGreen, redGreen, 1 - 0.4f * rain);
        }
        if (thunder > 0) sky = ARGB.scaleRGB(sky, 1 - thunder / 2);
        float range = Math.min(chunks * 16f, fogEnd);
        float visibility = Mth.clampedLerp(range / 512f, 0.25f, 1);
        float skyWeight = 1 - (float) Math.sqrt(Math.sqrt(visibility));
        return ARGB.srgbLerp(skyWeight, haze, sky);
    }

    public static int adjustHeightBasedFogColors(ClientLevel clientLevel, Camera camera, FogType type, int i) {
        double f = (camera.position().y() - 64) * 0.03125F;
        if (f < 1.0 && type != FogType.LAVA && type != FogType.POWDER_SNOW) {
            if (f < 0.0F) {
                f = 0.0F;
            }
            f *= f;

            int multiplier = ARGB.colorFromFloat(1.0F, (float) Math.clamp(f, 0.2F, 1.0F), (float) Math.clamp(f, 0.2F, 1.0F), (float) Math.clamp(f * 1.25F, 0.2F * 1.25F, 1.0F));
            i = ARGB.multiply(i, multiplier);
        }
        double d0 = (camera.position().y() - (double) clientLevel.getMinY()) * 0.03125F;
        if (d0 < 1.0 && type != FogType.LAVA && type != FogType.POWDER_SNOW) {
            if (d0 < 0.0) {
                d0 = 0.0;
            }
            d0 *= d0;
            if (d0 != 0.0) {
                int multiplier = ARGB.colorFromFloat(1.0F, (float) d0, (float) d0, (float) d0);
                i = ARGB.multiply(i, multiplier);
            }
        }
        return i;
    }

    public static float timeOfDay(long dayTime) {
        double d0 = Mth.frac((double) dayTime / (double) 24000.0F - (double) 0.25F);
        double d1 = (double) 0.5F - Math.cos(d0 * Math.PI) / (double) 2.0F;
        return (float) (d0 * (double) 2.0F + d1) / 3.0F;
    }
}

package mekanism.port.core.client;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.material.FogType;

/** Изменяем туман среды после его расчёта Minecraft. Ограничение дальности чанков остаётся ванильным. */
public record ViewportEvent(Camera getCamera, FogType getType, FogData data) {
    public float getRed() { return data.color.x; }
    public float getGreen() { return data.color.y; }
    public float getBlue() { return data.color.z; }
    public void setRed(float red) { data.color.x = red; }
    public void setGreen(float green) { data.color.y = green; }
    public void setBlue(float blue) { data.color.z = blue; }
    public float getFarPlaneDistance() { return data.environmentalEnd; }
    public void setNearPlaneDistance(float distance) { data.environmentalStart = distance; }
    public void setFarPlaneDistance(float distance) { data.environmentalEnd = distance; }
    public void scaleFarPlaneDistance(float factor) { setFarPlaneDistance(factor * getFarPlaneDistance()); }
}

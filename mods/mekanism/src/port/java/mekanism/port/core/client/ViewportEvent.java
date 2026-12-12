package mekanism.port.core.client;

import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;

/** Параметры оригинального модуля ночного зрения. Подключение прохода тумана отложено. */
public interface ViewportEvent {
    interface ComputeFogColor {
        float getRed();
        float getGreen();
        float getBlue();
        void setRed(float red);
        void setGreen(float green);
        void setBlue(float blue);
    }

    interface RenderFog {
        Camera getCamera();
        FogType getType();
        float getFarPlaneDistance();
        void setNearPlaneDistance(float distance);
        void setFarPlaneDistance(float distance);
        default void scaleFarPlaneDistance(float factor) { setFarPlaneDistance(factor * getFarPlaneDistance()); }
    }
}

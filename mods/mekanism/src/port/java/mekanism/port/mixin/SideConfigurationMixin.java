package mekanism.port.mixin;

import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.port.core.SideNotifications;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileComponentConfig.class)
abstract class SideConfigurationMixin {
    // Кабели Fabric могут хранить список входов до neighborChanged. Оповещаем только соседа
    // на изменённой стороне, после сброса кэшей Mekanism. Загрузка NBT сюда не попадает.
    @Inject(method = "sideChanged", at = @At("RETURN"))
    private void mekanism$notifyPort(TransmissionType type, RelativeSide side, CallbackInfo ci) {
        var config = (TileComponentConfig) (Object) this;
        SideNotifications.changed(config, side.getDirection(config.tile.getDirection()));
    }
}

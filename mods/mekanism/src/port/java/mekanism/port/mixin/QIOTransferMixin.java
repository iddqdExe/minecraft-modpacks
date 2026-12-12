package mekanism.port.mixin;

import mekanism.api.security.SecurityMode;
import mekanism.common.inventory.container.QIOItemViewerContainer;
import mekanism.common.lib.security.SecurityUtils;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotPlace;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotShiftTake;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotTake;
import mekanism.port.neo.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PacketQIOItemViewerSlotTake.class, PacketQIOItemViewerSlotShiftTake.class, PacketQIOItemViewerSlotPlace.class})
abstract class QIOTransferMixin {
    // Пакет может прийти до очередной проверки меню на серверном тике.
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void mekanism$checkTransfer(IPayloadContext context, CallbackInfo ci) {
        var player = context.player();
        if (player.containerMenu instanceof QIOItemViewerContainer menu) {
            var tile = menu.getTileEntity();
            if ((tile != null && tile.getLevel() != player.level()) || !menu.stillValid(player) || !menu.canPlayerAccess(player)) {
                ci.cancel();
                return;
            }
            var frequency = menu.getFrequency();
            if (frequency == null || !frequency.isValid() || frequency.isRemoved() ||
                    (frequency.getSecurity() == SecurityMode.TRUSTED && !frequency.ownerMatches(player.getUUID()) &&
                            !SecurityUtils.get().isTrusted(SecurityMode.TRUSTED, frequency.getOwner(), player.getUUID()))) {
                ci.cancel();
            }
        }
    }
}

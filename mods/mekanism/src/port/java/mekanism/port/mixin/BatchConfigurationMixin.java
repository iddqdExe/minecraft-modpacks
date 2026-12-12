package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mekanism.common.network.to_server.configuration_update.PacketBatchConfiguration;
import mekanism.port.core.SideNotifications;
import mekanism.port.neo.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PacketBatchConfiguration.class)
abstract class BatchConfigurationMixin {
    @WrapMethod(method = "handle")
    private void mekanism$batchUpdates(IPayloadContext context, Operation<Void> handle) {
        SideNotifications.batch(() -> handle.call(context));
    }
}

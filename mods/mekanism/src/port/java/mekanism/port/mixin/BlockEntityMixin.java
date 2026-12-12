package mekanism.port.mixin;

import mekanism.common.tile.base.TileEntityUpdateable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
abstract class BlockEntityMixin {
    // В пакетах чанка и отдельного обновления приходит сокращённое состояние.
    // Десериализация полного серверного NBT остаётся ванильной.
    @Inject(method = "loadWithComponents", at = @At("HEAD"), cancellable = true)
    private void mekanism$updateTag(ValueInput input, CallbackInfo ci) {
        if ((Object) this instanceof TileEntityUpdateable tile && tile.getLevel() != null
                && tile.getLevel().isClientSide()) {
            tile.handleUpdateTag(input);
            ci.cancel();
        }
    }
}

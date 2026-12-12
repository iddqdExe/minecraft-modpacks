package mekanism.port.mixin;

import mekanism.common.tile.TileEntityPersonalChest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(TileEntityPersonalChest.class)
abstract class PersonalChestSoundMixin {
    // Ваниль вычисляет центр звука по ChestBlock.TYPE. Персональный сундук
    // всегда одиночный и у его блока нет свойства для объединения половин.
    @ModifyArg(method = {"onOpen", "onClose"}, index = 2, require = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/ChestBlockEntity;playSound(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/sounds/SoundEvent;)V"))
    private BlockState mekanism$singleChest(BlockState state) {
        return Blocks.CHEST.defaultBlockState();
    }
}

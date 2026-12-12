package mekanism.port.mixin;

import mekanism.common.content.tank.TankMultiblockData;
import mekanism.common.lib.multiblock.MekanismMultiblocks;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.lib.multiblock.MultiblockManager;
import mekanism.common.lib.multiblock.Structure;
import mekanism.common.lib.transaction.TransactionHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TankMultiblockData.class)
abstract class DynamicTankRemovalMixin extends MultiblockData {
    private DynamicTankRemovalMixin(BlockEntity tile) {
        super(tile);
    }

    @Override public void remove(LevelReader world, Structure oldStructure) {
        // После remove идентификатор уже сброшен и обработчик конца тика не
        // найдёт кэш для изменений, сделанных непосредственно перед разборкой.
        if (world instanceof ServerLevel level && inventoryID != null && isDirty()) {
            var cache = MultiblockManager.get(level, MekanismMultiblocks.TANK).getCache(inventoryID);
            if (cache != null) {
                try (var tx = TransactionHelper.openTransactionSafe()) {
                    cache.sync((TankMultiblockData) (Object) this, tx);
                    tx.commit();
                }
            }
        }
        super.remove(world, oldStructure);
    }
}

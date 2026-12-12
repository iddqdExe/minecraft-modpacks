package rearth.oritech.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import rearth.oritech.block.base.block.MultiblockMachine;

// Порт: onLoad из IBlockEntityExtension NeoForge. Событие ServerBlockEntityEvents.BLOCK_ENTITY_LOAD (Oritech.java) кладёт
// блок-сущность в MachineLoadQueue, а та вызывает onLoad в начале тика уровня, когда чанк загружен, как freshBlockEntities NeoForge.
public interface MachineControllerLifecycle {

    default void onLoad() {

        if (!(this instanceof BlockEntity blockEntity) || !(blockEntity.getLevel() instanceof ServerLevel))
            return;

        // Multiblocks provide addon slots, so restore them before scanning addons.
        if (this instanceof MultiblockMachineController multiblockController)
            multiblockController.rescanMultiblock();
        if (this instanceof MachineAddonController addonController) {
            var state = blockEntity.getBlockState();
            if (!state.hasProperty(MultiblockMachine.ASSEMBLED) || state.getValue(MultiblockMachine.ASSEMBLED))
                addonController.initAddons();
            else
                addonController.resetAddons();
        }

        blockEntity.setChanged();
    }
}

package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import mekanism.common.lib.inventory.personalstorage.PersonalStorageManager;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.transaction.RootCommitJournal;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(PersonalStorageManager.class)
abstract class PersonalStorageRemovalMixin {
    // Компонент предмета откатывается средствами Fabric. Удаление из SavedData
    // должно происходить только при подтверждении той же внешней транзакции.
    @WrapOperation(method = "deleteInventory", at = @At(value = "INVOKE",
            target = "Lmekanism/common/lib/inventory/personalstorage/PersonalStorageData;removeInventory(Ljava/util/UUID;)V"))
    private static void mekanism$commitRemoval(@Coerce Object storage, UUID id, Operation<Void> remove,
            ItemAccess access, @Nullable TransactionContext transaction) {
        if (access.getResource().has(MekanismDataComponents.PERSONAL_STORAGE_ID.get())) {
            return; // Обмен предмета отклонён.
        }
        if (transaction == null) {
            remove.call(storage, id);
        } else {
            new RootCommitJournal(() -> remove.call(storage, id)).updateSnapshots(transaction);
        }
    }
}

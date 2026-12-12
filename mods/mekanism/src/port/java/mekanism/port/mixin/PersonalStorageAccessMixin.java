package mekanism.port.mixin;

import mekanism.common.inventory.container.item.MekanismItemContainer;
import mekanism.common.inventory.container.item.PersonalStorageItemContainer;
import mekanism.common.lib.inventory.personalstorage.AbstractPersonalStorageItemInventory;
import mekanism.common.lib.inventory.personalstorage.PersonalStorageManager;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.port.neo.transfer.access.ItemAccess;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PersonalStorageItemContainer.class)
abstract class PersonalStorageAccessMixin extends MekanismItemContainer {
    @Shadow @Final private AbstractPersonalStorageItemInventory itemInventory;

    private PersonalStorageAccessMixin(ContainerTypeRegistryObject<?> type, int id, Inventory inv, InteractionHand hand, ItemAccess access) {
        super(type, id, inv, hand, access);
    }

    // Слоты привязаны к инвентарю при открытии. Замена предмета в том же
    // месте на другой личный сундук не должна оставлять доступ к старым слотам.
    @Override public boolean stillValid(Player player) {
        return super.stillValid(player) && (player.level().isClientSide() ||
                canPlayerAccess(player) && PersonalStorageManager.getInventoryIfPresent(itemAccess, null) == itemInventory);
    }
}

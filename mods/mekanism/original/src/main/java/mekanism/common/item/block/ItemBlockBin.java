package mekanism.common.item.block;

import mekanism.port.neo.common.ItemHooks;

import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.basic.BlockBin;
import mekanism.common.component.LockData;
import mekanism.common.item.interfaces.IDroppableContents.IDroppableAttachmentContents;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tier.BinTier;
import mekanism.common.util.InventoryUtils;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import mekanism.port.neo.transfer.item.ItemResource;

public class ItemBlockBin extends BlockItem implements ItemHooks.Destroyed, IDroppableAttachmentContents {

    public ItemBlockBin(BlockBin block, Item.Properties properties) {
        super(block, properties
              .component(MekanismDataComponents.BIN_TIER.get(), Attribute.getTierNN(block, BinTier.class))
              .component(MekanismDataComponents.LOCK.get(), LockData.EMPTY)
        );
    }

    @Override
    public void onDestroyed(ItemEntity item, DamageSource damageSource) {
        //Try to drop the inventory contents if we are a block item that persists our inventory
        InventoryUtils.dropItemContents(item, damageSource);
    }

    @Override
    public boolean canContentsDrop(ItemResource itemType) {
            BinTier tier = itemType.get(MekanismDataComponents.BIN_TIER.get());
        return tier == null || !tier.isCreative();
    }
}

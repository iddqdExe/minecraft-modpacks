package rearth.oritech.port.neo.capabilities;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import rearth.oritech.port.neo.transfer.access.ItemAccess;

/** Регистрация capability, как событие NeoForge; на Fabric вызывается один раз при запуске мода. */
public class RegisterCapabilitiesEvent {
    public <T, C, BE extends BlockEntity> void registerBlockEntity(BlockCapability<T, C> capability, BlockEntityType<BE> type, ICapabilityProvider<? super BE, C, T> provider) {
        capability.registerBlockEntity(type, provider);
    }

    public <T, C> void registerBlock(BlockCapability<T, C> capability, BlockCapability.IBlockCapabilityProvider<T, C> provider, Block... blocks) {
        capability.registerBlock(provider, blocks);
    }

    public <T> void registerItem(ItemCapability<T, ItemAccess> capability, ICapabilityProvider<ItemStack, ItemAccess, T> provider, ItemLike... items) {
        capability.registerForItems(provider, items);
    }
}

package mekanism.port.neo.capabilities;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Регистрация capability, как событие NeoForge; на Fabric вызывается один раз при запуске мода. */
public class RegisterCapabilitiesEvent {
    public <T, C, BE extends BlockEntity> void registerBlockEntity(BlockCapability<T, C> capability, BlockEntityType<BE> type, ICapabilityProvider<? super BE, C, T> provider) {
        capability.registerBlockEntity(type, provider);
    }

    public <T, C> void registerBlock(BlockCapability<T, C> capability, BlockCapability.IBlockCapabilityProvider<T, C> provider, Block... blocks) {
        capability.registerBlock(provider, blocks);
    }

    public <T, C> void registerItem(ItemCapability<T, C> capability, ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
        capability.registerForItems(provider, items);
    }

    public <T, C, E extends Entity> void registerEntity(EntityCapability<T, C> capability, EntityType<E> type,
                                                        ICapabilityProvider<? super E, C, T> provider) {
        capability.register(type, provider);
    }

    public void setProxyable(BlockCapability<?, ?> capability) {
        capability.setProxyable();
    }
}

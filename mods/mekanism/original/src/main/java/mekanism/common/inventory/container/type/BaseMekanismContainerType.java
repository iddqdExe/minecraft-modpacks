package mekanism.common.inventory.container.type;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import mekanism.port.neo.network.IContainerFactory;

public abstract class BaseMekanismContainerType<CONTAINER extends AbstractContainerMenu, FACTORY> extends ExtendedMenuType<CONTAINER, byte[]> {

    protected final FACTORY mekanismConstructor;

    protected BaseMekanismContainerType(FACTORY mekanismConstructor, IContainerFactory<CONTAINER> constructor) {
        super(constructor::createWithData, IContainerFactory.OPENING_DATA);
        this.mekanismConstructor = mekanismConstructor;
    }
}

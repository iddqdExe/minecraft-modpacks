package mekanism.common.component.containers.creator;

import mekanism.port.neo.transfer.access.ItemAccess;

@FunctionalInterface
public interface IBasicContainerCreator<CONTAINER> {

    CONTAINER create(ItemAccess attachedAccess, int containerIndex);
}
package mekanism.port.neo.transfer.resource;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;

/** Ресурс с типом из реестра и компонентами данных. */
public interface DataComponentHolderResource<T> extends RegisteredResource<T>, DataComponentHolder {
    T value();

    Holder<T> typeHolder();

    DataComponentPatch getComponentsPatch();

    <D> DataComponentHolderResource<T> with(DataComponentType<D> type, D data);
}

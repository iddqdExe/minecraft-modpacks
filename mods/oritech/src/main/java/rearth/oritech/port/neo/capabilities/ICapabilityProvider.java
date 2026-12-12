package rearth.oritech.port.neo.capabilities;

import org.jetbrains.annotations.Nullable;

/** Поставщик capability для объекта (блок-сущность, предмет) в данном контексте. */
@FunctionalInterface
public interface ICapabilityProvider<O, C, T> {
    @Nullable
    T getCapability(O object, C context);
}

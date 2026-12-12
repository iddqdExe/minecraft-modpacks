package rearth.oritech.port.neo.transfer;

import rearth.oritech.port.neo.transfer.resource.Resource;

/** Прямая запись ресурса в индекс без транзакции (например, StacksResourceHandler::set). */
@FunctionalInterface
public interface IndexModifier<T extends Resource> {
    void set(int index, T resource, int amount);
}

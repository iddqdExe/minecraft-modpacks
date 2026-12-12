package mekanism.common.component;

import mekanism.port.bus.api.IEventBus;

@FunctionalInterface
public interface IComponentAware {

    void addComponents(IEventBus eventBus);
}
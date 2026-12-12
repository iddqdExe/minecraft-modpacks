package mekanism.port.neo.common;

import mekanism.port.bus.api.IEventBus;

public final class NeoForge {
    public static final IEventBus EVENT_BUS = new IEventBus();

    private NeoForge() {}
}

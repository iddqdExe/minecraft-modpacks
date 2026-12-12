package mekanism.port.fml;

import mekanism.port.bus.api.IEventBus;

public final class ModLoader {
    public static final IEventBus BUS = new IEventBus();
    private ModLoader() {}
    public static <E> E postEvent(E event) { return BUS.post(event); }
}

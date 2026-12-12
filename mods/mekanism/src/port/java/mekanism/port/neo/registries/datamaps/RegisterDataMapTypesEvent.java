package mekanism.port.neo.registries.datamaps;

import mekanism.port.bus.api.Event;
import mekanism.port.fml.event.IModBusEvent;

public final class RegisterDataMapTypesEvent extends Event implements IModBusEvent {
    public void register(DataMapType<?, ?> type) {
        DataMaps.register(type);
    }
}

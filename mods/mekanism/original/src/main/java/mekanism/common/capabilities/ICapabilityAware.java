package mekanism.common.capabilities;

import mekanism.port.neo.capabilities.RegisterCapabilitiesEvent;

@FunctionalInterface
public interface ICapabilityAware {

    void attachCapabilities(RegisterCapabilitiesEvent event);
}
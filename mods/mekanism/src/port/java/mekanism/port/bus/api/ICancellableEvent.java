package mekanism.port.bus.api;

public interface ICancellableEvent {
    boolean isCanceled();
    void setCanceled(boolean canceled);
}

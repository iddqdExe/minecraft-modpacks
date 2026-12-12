package mekanism.port.neo.common.world.chunk;

public final class RegisterTicketControllersEvent {
    public void register(TicketController controller) {
        controller.register();
    }
}

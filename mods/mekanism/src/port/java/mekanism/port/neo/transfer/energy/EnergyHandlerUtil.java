package mekanism.port.neo.transfer.energy;

public final class EnergyHandlerUtil {
    private EnergyHandlerUtil() {}

    public static boolean isFull(EnergyHandler handler) {
        return handler.getAmountAsLong() >= handler.getCapacityAsLong();
    }
}

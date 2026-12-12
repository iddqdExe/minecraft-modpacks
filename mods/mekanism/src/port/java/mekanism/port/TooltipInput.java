package mekanism.port;

import java.util.function.BooleanSupplier;

/** Поставщик назначается клиентской точкой входа, выделенный сервер не загружает код клиента. */
public final class TooltipInput {
    private static BooleanSupplier shift = () -> false;
    private TooltipInput() {}
    public static void register(BooleanSupplier pressed) { shift = pressed; }
    public static boolean shiftDown() { return shift.getAsBoolean(); }
}

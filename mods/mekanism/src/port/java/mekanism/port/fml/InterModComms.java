package mekanism.port.fml;

import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;

/** Доставка только установленным адресатам, объявившим точку входа Fabric для IMC. */
public final class InterModComms {
    private InterModComms() {}

    public interface Receiver {
        void receive(String method, Supplier<?> value);
    }

    public static boolean sendTo(String modId, String method, Supplier<?> value) {
        boolean delivered = false;
        for (var entry : FabricLoader.getInstance().getEntrypointContainers("mekanism:imc", Receiver.class)) {
            if (modId.equals(entry.getProvider().getMetadata().getId())) {
                entry.getEntrypoint().receive(method, value);
                delivered = true;
            }
        }
        return delivered;
    }
}

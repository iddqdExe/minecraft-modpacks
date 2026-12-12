package mekanism.port;

import java.util.Arrays;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Загрузка через Fabric Loader проверяет применение клиентских инъекций без запуска игры. */
class ClientUseMixinTest {
    @Test
    void transformsClientInteraction() {
        var methods = Arrays.stream(MultiPlayerGameMode.class.getDeclaredMethods()).map(method -> method.getName()).toList();
        assertTrue(methods.stream().anyMatch(name -> name.contains("mekanism$skipBlock")));
        assertTrue(methods.stream().anyMatch(name -> name.contains("mekanism$skipItem")));
    }
}

package mekanism.port;

import mekanism.TestChemicals;
import mekanism.api.chemical.ChemicalResource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChemicalLifecycleTest {
    @Test
    void localClientKeepsServerHolderAndRemoteClientClearsOnDisconnect() {
        var client = TestChemicals.world(-1);
        var clientHolder = ChemicalResource.EMPTY.typeHolder();
        var server = TestChemicals.world(-2);
        var serverHolder = ChemicalResource.EMPTY.typeHolder();
        assertNotSame(clientHolder, serverHolder);
        try {
            ChemicalLifecycle.tagsLoaded(client, true, true);
            assertSame(serverHolder, ChemicalResource.EMPTY.typeHolder());
            ChemicalLifecycle.tagsLoaded(client, true, false);
            assertSame(clientHolder, ChemicalResource.EMPTY.typeHolder());
            ChemicalLifecycle.disconnect();
            assertThrows(NullPointerException.class, ChemicalResource.EMPTY::typeHolder);
            ChemicalLifecycle.tagsLoaded(server, false, true);
            assertSame(serverHolder, ChemicalResource.EMPTY.typeHolder());
        } finally {
            ChemicalLifecycle.clear();
        }
    }
}

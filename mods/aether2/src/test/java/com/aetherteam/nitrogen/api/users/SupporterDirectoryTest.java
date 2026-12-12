package com.aetherteam.nitrogen.api.users;

import com.google.common.base.Ticker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@ResourceLock(Resources.SYSTEM_PROPERTIES)
class SupporterDirectoryTest {
    private static final UUID FIRST = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID SECOND = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final String DATABASE = """
            [{"uuid":"AAAAAAAA-AAAA-AAAA-AAAA-AAAAAAAAAAAA","currentTier":2}]
            """;
    private final AtomicInteger calls = new AtomicInteger();
    private CompletableFuture<String> response = CompletableFuture.completedFuture(DATABASE);
    private long now;
    private final Ticker clock = new Ticker() {
        @Override public long read() { return now; }
    };
    private final SupporterDirectory directory = newDirectory();
    private String previous;

    private SupporterDirectory newDirectory() {
        return new SupporterDirectory(clock, () -> {
            calls.incrementAndGet();
            return response;
        });
    }

    @BeforeEach
    void enableOnlyTheFakeSource() {
        previous = System.setProperty("nitrogen.offline", "false");
    }

    @AfterEach
    void restoreProperty() {
        if (previous == null) System.clearProperty("nitrogen.offline");
        else System.setProperty("nitrogen.offline", previous);
    }

    @Test
    void disabledUnlessExplicitlyEnabled() {
        System.clearProperty("nitrogen.offline");
        assertTrue(directory.lookup(FIRST).join().isEmpty());
        System.setProperty("nitrogen.offline", "invalid");
        assertTrue(directory.lookup(FIRST).join().isEmpty());
        System.setProperty("nitrogen.offline", "true");
        assertTrue(directory.lookup(FIRST).join().isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void concurrentLookupsShareOneDownloadAndResolveTheirOwnUuid() {
        response = new CompletableFuture<>();
        var first = directory.lookup(FIRST);
        var second = directory.lookup(SECOND);
        var reconnect = directory.lookup(FIRST);
        assertFalse(first.isDone());
        response.complete(DATABASE);
        assertEquals(2, first.join().orElseThrow().get("currentTier").getAsInt());
        assertTrue(second.join().isEmpty());
        assertEquals(first.join(), reconnect.join());
        assertEquals(1, calls.get());
    }

    @Test
    void presenceAndAbsenceAreCachedForOneHour() {
        assertTrue(directory.lookup(FIRST).join().isPresent());
        response = CompletableFuture.completedFuture("[]");
        now = Duration.ofHours(1).toNanos() - 1;
        assertTrue(directory.lookup(FIRST).join().isPresent());
        assertTrue(directory.lookup(SECOND).join().isEmpty());
        assertEquals(1, calls.get());
        now++;
        assertTrue(directory.lookup(FIRST).join().isEmpty());
        assertTrue(directory.lookup(SECOND).join().isEmpty());
        assertEquals(2, calls.get());
    }

    @Test
    void errorsAndInvalidDatabaseAreCachedThenRetried() {
        response = CompletableFuture.failedFuture(new IOException("test failure"));
        assertTrue(directory.lookup(FIRST).join().isEmpty());
        response = CompletableFuture.completedFuture("{}");
        now = Duration.ofMinutes(5).toNanos() - 1;
        assertTrue(directory.lookup(SECOND).join().isEmpty());
        assertEquals(1, calls.get());
        now++;
        assertTrue(directory.lookup(SECOND).join().isEmpty());
        assertEquals(2, calls.get());
        response = CompletableFuture.completedFuture(DATABASE);
        assertTrue(directory.lookup(FIRST).join().isEmpty());
        now += Duration.ofMinutes(5).toNanos();
        assertTrue(directory.lookup(FIRST).join().isPresent());
        assertEquals(3, calls.get());
    }

    @Test
    void packetLimitIsPerPlayerAndDoesNotBlockNormalLogin() {
        assertTrue(directory.allowRefresh(FIRST));
        for (int i = 0; i < 1000; i++) assertFalse(directory.allowRefresh(FIRST));
        assertTrue(directory.allowRefresh(SECOND));
        assertTrue(directory.lookup(FIRST).join().isPresent());
        now = Duration.ofMinutes(1).toNanos() - 1;
        assertFalse(directory.allowRefresh(FIRST));
        now++;
        assertTrue(directory.allowRefresh(FIRST));
    }

    @Test
    void worldChangeResetsCooldownAndDoesNotReuseInflightData() {
        response = new CompletableFuture<>();
        var oldResponse = response;
        assertTrue(directory.allowRefresh(FIRST));
        var oldLogin = directory.lookup(FIRST);
        response = CompletableFuture.completedFuture("[]");
        var next = newDirectory();
        assertTrue(next.allowRefresh(FIRST));
        assertTrue(next.lookup(FIRST).join().isEmpty());
        oldResponse.complete(DATABASE);
        assertTrue(oldLogin.join().isPresent());
        assertTrue(next.lookup(FIRST).join().isEmpty());
        assertEquals(2, calls.get());
    }
}

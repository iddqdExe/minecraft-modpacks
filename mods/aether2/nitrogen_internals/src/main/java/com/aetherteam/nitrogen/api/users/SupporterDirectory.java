package com.aetherteam.nitrogen.api.users;

import com.google.common.base.Ticker;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Один экземпляр на сервер. В ответе GitHub сразу весь список, включая данные других игроков. */
final class SupporterDirectory {
    private static final long SUCCESS_TTL = Duration.ofHours(1).toNanos();
    private static final long FAILURE_TTL = Duration.ofMinutes(5).toNanos();

    private record Snapshot(Map<UUID, JsonObject> users, long expiresAt) {}

    private final Ticker ticker;
    private final Supplier<CompletableFuture<String>> fetch;
    private final Cache<UUID, Boolean> cooldowns;
    private CompletableFuture<Snapshot> snapshot;

    SupporterDirectory(Ticker ticker, Supplier<CompletableFuture<String>> fetch) {
        this.ticker = ticker;
        this.fetch = fetch;
        this.cooldowns = CacheBuilder.newBuilder().ticker(ticker).maximumSize(4096)
                .expireAfterWrite(Duration.ofMinutes(1)).build();
    }

    // Лимит только для пакетов клиента. Повторный вход должен сразу получить сохранённые данные.
    boolean allowRefresh(UUID uuid) {
        return cooldowns.asMap().putIfAbsent(uuid, Boolean.TRUE) == null;
    }

    CompletableFuture<Optional<JsonObject>> lookup(UUID uuid) {
        if (!"false".equalsIgnoreCase(System.getProperty("nitrogen.offline"))) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return database().thenApply(data -> Optional.ofNullable(data.users().get(uuid)));
    }

    private synchronized CompletableFuture<Snapshot> database() {
        if (snapshot != null) {
            var data = snapshot.getNow(null);
            if (data == null || ticker.read() - data.expiresAt() < 0) return snapshot;
        }

        CompletableFuture<String> response;
        try {
            response = fetch.get();
        } catch (RuntimeException e) {
            response = CompletableFuture.failedFuture(e);
        }
        snapshot = response.thenApply(SupporterDirectory::index).handle((users, error) -> {
            if (error != null) {
                System.getLogger(SupporterDirectory.class.getName()).log(System.Logger.Level.DEBUG,
                        "Unable to load supporter data", error);
                return new Snapshot(Map.of(), ticker.read() + FAILURE_TTL);
            }
            return new Snapshot(users, ticker.read() + SUCCESS_TTL);
        });
        return snapshot;
    }

    private static Map<UUID, JsonObject> index(String body) {
        Map<UUID, JsonObject> users = new HashMap<>();
        for (var entry : JsonParser.parseString(body).getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            var id = entry.getAsJsonObject().get("uuid");
            if (id == null || !id.isJsonPrimitive()) continue;
            String value = id.getAsString();
            if (value.length() != 36) continue;
            try {
                users.putIfAbsent(UUID.fromString(value), entry.getAsJsonObject());
            } catch (IllegalArgumentException ignored) {
                // Повреждённая запись не мешает загрузить остальных пользователей.
            }
        }
        return users;
    }
}

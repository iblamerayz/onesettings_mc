package com.onesettings.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.onesettings.TestSupport;
import com.onesettings.config.PluginConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.storage.PreferenceStorage;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PreferenceServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void unloadBeforeLoadCompletesDoesNotLeakOfflinePlayerIntoCache() throws Exception {
        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        PluginConfig config = new PluginConfig(plugin);
        CompletableFuture<PlayerPreferences> delayedLoad = new CompletableFuture<>();
        PlayerPreferences custom = new PlayerPreferences(false, false, false, false, false);

        PreferenceStorage storage = new PreferenceStorage() {
            @Override
            public CompletableFuture<PlayerPreferences> load(UUID uuid, PlayerPreferences defaults) {
                return delayedLoad;
            }

            @Override
            public CompletableFuture<Void> save(UUID uuid, PlayerPreferences preferences) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public void flushAndClose() {}
        };

        PreferenceService service = new PreferenceService(storage, config, Logger.getLogger("PrefTest"));
        UUID playerId = UUID.randomUUID();

        CompletableFuture<PlayerPreferences> loadFuture = service.loadPlayer(playerId);
        service.unloadPlayer(playerId).join();
        delayedLoad.complete(custom);
        loadFuture.join();

        assertEquals(config.defaults(), service.get(playerId));
        assertTrue(service.get(playerId).privateMessages());
    }

    @Test
    void updateBeforeLoadCompletesPreservesLoadedPreferences() throws Exception {
        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        PluginConfig config = new PluginConfig(plugin);
        CountDownLatch loadStarted = new CountDownLatch(1);
        CountDownLatch allowLoadFinish = new CountDownLatch(1);
        PlayerPreferences savedOnDisk = new PlayerPreferences(false, true, false, true, true);
        AtomicReference<PlayerPreferences> lastSaved = new AtomicReference<>();

        PreferenceStorage storage = new PreferenceStorage() {
            @Override
            public CompletableFuture<PlayerPreferences> load(UUID uuid, PlayerPreferences defaults) {
                return CompletableFuture.supplyAsync(() -> {
                    loadStarted.countDown();
                    try {
                        allowLoadFinish.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                    return savedOnDisk;
                });
            }

            @Override
            public CompletableFuture<Void> save(UUID uuid, PlayerPreferences preferences) {
                lastSaved.set(preferences);
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public void flushAndClose() {}
        };

        PreferenceService service = new PreferenceService(storage, config, Logger.getLogger("PrefTest"));
        UUID playerId = UUID.randomUUID();

        service.loadPlayer(playerId);
        assertTrue(loadStarted.await(5, TimeUnit.SECONDS));

        CompletableFuture<PlayerPreferences> updateFuture = CompletableFuture.supplyAsync(() ->
            service.update(playerId, prefs -> prefs.withPublicChat(false))
        );
        allowLoadFinish.countDown();

        PlayerPreferences updated = updateFuture.get(5, TimeUnit.SECONDS);
        assertFalse(updated.privateMessages());
        assertFalse(updated.playerVisibility());
        assertFalse(updated.publicChat());
        assertEquals(updated, lastSaved.get());
    }

    @Test
    void failedLoadFallsBackToDefaultsAndResetAndUnloadFlushToStorage() throws Exception {
        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        PluginConfig config = new PluginConfig(plugin);
        AtomicReference<PlayerPreferences> lastSaved = new AtomicReference<>();

        PreferenceStorage storage = new PreferenceStorage() {
            @Override
            public CompletableFuture<PlayerPreferences> load(UUID uuid, PlayerPreferences defaults) {
                return CompletableFuture.failedFuture(new RuntimeException("disk error"));
            }

            @Override
            public CompletableFuture<Void> save(UUID uuid, PlayerPreferences preferences) {
                lastSaved.set(preferences);
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public void flushAndClose() {}
        };

        PreferenceService service = new PreferenceService(storage, config, Logger.getLogger("PrefTest"));
        UUID playerId = UUID.randomUUID();

        PlayerPreferences loaded = service.loadPlayer(playerId).join();
        assertEquals(config.defaults(), loaded);

        PlayerPreferences modified = service.update(playerId, prefs -> prefs.withPrivateMessages(false));
        assertFalse(modified.privateMessages());
        assertEquals(modified, lastSaved.get());

        PlayerPreferences reset = service.resetToDefaults(playerId);
        assertEquals(config.defaults(), reset);
        assertEquals(config.defaults(), lastSaved.get());

        lastSaved.set(null);
        service.unloadPlayer(playerId).join();
        assertEquals(config.defaults(), lastSaved.get());
    }
}

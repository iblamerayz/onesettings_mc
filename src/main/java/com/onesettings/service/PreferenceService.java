package com.onesettings.service;

import com.onesettings.config.PluginConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.storage.PreferenceStorage;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe in-memory preference cache backed by {@link PreferenceStorage}.
 */
public final class PreferenceService {

    private final PreferenceStorage storage;
    private final PluginConfig pluginConfig;
    private final Logger logger;
    private final ConcurrentHashMap<UUID, PlayerPreferences> cache = new ConcurrentHashMap<>();

    public PreferenceService(PreferenceStorage storage, PluginConfig pluginConfig, Logger logger) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.pluginConfig = Objects.requireNonNull(pluginConfig, "pluginConfig");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Loads a player's preferences asynchronously and caches the result.
     */
    public CompletableFuture<PlayerPreferences> loadPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        PlayerPreferences defaults = pluginConfig.defaults();
        return storage.load(playerId, defaults)
            .handle((loaded, throwable) -> {
                if (throwable != null) {
                    logger.log(Level.WARNING, "Failed to load preferences for " + playerId + ", using defaults", throwable);
                    cache.putIfAbsent(playerId, defaults);
                    return cache.getOrDefault(playerId, defaults);
                }
                PlayerPreferences resolved = loaded != null ? loaded : defaults;
                cache.putIfAbsent(playerId, resolved);
                return cache.getOrDefault(playerId, resolved);
            });
    }

    /**
     * Returns the cached preferences for the given player, or configured defaults if not loaded.
     * Safe to call from any thread.
     */
    public PlayerPreferences get(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return cache.getOrDefault(playerId, pluginConfig.defaults());
    }

    /**
     * Atomically updates a player's cached preferences and persists the change asynchronously.
     */
    public PlayerPreferences update(UUID playerId, UnaryOperator<PlayerPreferences> updater) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(updater, "updater");
        PlayerPreferences updated = cache.compute(playerId, (id, current) -> {
            PlayerPreferences base = current != null ? current : pluginConfig.defaults();
            return Objects.requireNonNull(updater.apply(base), "updater must not return null");
        });
        storage.save(playerId, updated).exceptionally(ex -> {
            logger.log(Level.WARNING, "Failed to save preferences for " + playerId, ex);
            return null;
        });
        return updated;
    }

    /**
     * Resets a player's preferences to the configured defaults and persists asynchronously.
     */
    public PlayerPreferences resetToDefaults(UUID playerId) {
        return update(playerId, ignored -> pluginConfig.defaults());
    }

    /**
     * Removes a player from the cache and flushes their last cached preferences to storage.
     */
    public CompletableFuture<Void> unloadPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        PlayerPreferences removed = cache.remove(playerId);
        if (removed == null) {
            return CompletableFuture.completedFuture(null);
        }
        return storage.save(playerId, removed).exceptionally(ex -> {
            logger.log(Level.WARNING, "Failed to save preferences on unload for " + playerId, ex);
            return null;
        });
    }

    /**
     * Flushes pending storage writes, closes storage, and clears the cache.
     */
    public void shutdown() {
        storage.flushAndClose();
        cache.clear();
    }
}

package com.onesettings.storage;

import com.onesettings.model.PlayerPreferences;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous persistence contract for {@link PlayerPreferences}.
 */
public interface PreferenceStorage {

    /**
     * Loads preferences for {@code uuid}, falling back to {@code defaults} when missing or invalid.
     */
    CompletableFuture<PlayerPreferences> load(UUID uuid, PlayerPreferences defaults);

    /**
     * Persists preferences for {@code uuid}.
     */
    CompletableFuture<Void> save(UUID uuid, PlayerPreferences preferences);

    /**
     * Flushes pending I/O tasks and shuts down any backing executor.
     */
    void flushAndClose();
}

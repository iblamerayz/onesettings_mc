package com.onesettings.storage;

import com.onesettings.model.PlayerPreferences;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * YAML-backed {@link PreferenceStorage} storing per-player files under {@code players/<uuid>.yml}.
 */
public final class YamlPreferenceStorage implements PreferenceStorage {

    private static final String KEY_PRIVATE_MESSAGES = "private-messages";
    private static final String KEY_TELEPORT_REQUESTS = "teleport-requests";
    private static final String KEY_PLAYER_VISIBILITY = "player-visibility";
    private static final String KEY_PUBLIC_CHAT = "public-chat";
    private static final String KEY_UI_SOUNDS = "ui-sounds";

    private final Path playersDir;
    private final Logger logger;
    private final ExecutorService executor;

    public YamlPreferenceStorage(Plugin plugin) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(), plugin.getLogger());
    }

    public YamlPreferenceStorage(Path dataFolder, Logger logger) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.playersDir = dataFolder.resolve("players");
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "onesettings-io");
            thread.setDaemon(false);
            return thread;
        });
    }

    @Override
    public CompletableFuture<PlayerPreferences> load(UUID uuid, PlayerPreferences defaults) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(defaults, "defaults");

        return CompletableFuture.supplyAsync(() -> loadSync(uuid, defaults), executor);
    }

    @Override
    public CompletableFuture<Void> save(UUID uuid, PlayerPreferences preferences) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(preferences, "preferences");

        return CompletableFuture.runAsync(() -> saveSync(uuid, preferences), executor);
    }

    @Override
    public void flushAndClose() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                logger.warning("Timed out waiting for onesettings-io executor to flush; forcing shutdown.");
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            logger.warning("Interrupted while flushing onesettings-io executor.");
            executor.shutdownNow();
        }
    }

    private PlayerPreferences loadSync(UUID uuid, PlayerPreferences defaults) {
        Path file = playerFile(uuid);
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        if (!Files.exists(file)) {
            return Files.exists(backup) ? readYamlFile(uuid, backup, defaults, true) : defaults;
        }

        PlayerPreferences primary = readYamlFile(uuid, file, defaults, false);
        if (primary != null) {
            return primary;
        }
        if (Files.exists(backup)) {
            PlayerPreferences recovered = readYamlFile(uuid, backup, defaults, true);
            if (recovered != null) {
                return recovered;
            }
        }
        return defaults;
    }

    private PlayerPreferences readYamlFile(UUID uuid, Path path, PlayerPreferences defaults, boolean isBackup) {
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(raw);

            return new PlayerPreferences(
                    yaml.getBoolean(KEY_PRIVATE_MESSAGES, defaults.privateMessages()),
                    yaml.getBoolean(KEY_TELEPORT_REQUESTS, defaults.teleportRequests()),
                    yaml.getBoolean(KEY_PLAYER_VISIBILITY, defaults.playerVisibility()),
                    yaml.getBoolean(KEY_PUBLIC_CHAT, defaults.publicChat()),
                    yaml.getBoolean(KEY_UI_SOUNDS, defaults.uiSounds())
            );
        } catch (InvalidConfigurationException | IOException | RuntimeException ex) {
            logger.warning("Malformed or unreadable " + (isBackup ? "backup " : "") + "preference file for " + uuid
                    + " (" + path.getFileName() + "): " + ex.getMessage() + (isBackup ? ". Using defaults." : "."));
            return null;
        }
    }

    private void saveSync(UUID uuid, PlayerPreferences preferences) {
        Path file = playerFile(uuid);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(KEY_PRIVATE_MESSAGES, preferences.privateMessages());
        yaml.set(KEY_TELEPORT_REQUESTS, preferences.teleportRequests());
        yaml.set(KEY_PLAYER_VISIBILITY, preferences.playerVisibility());
        yaml.set(KEY_PUBLIC_CHAT, preferences.publicChat());
        yaml.set(KEY_UI_SOUNDS, preferences.uiSounds());

        try {
            AtomicFiles.writeUtf8Atomic(file, yaml.saveToString());
        } catch (IOException ex) {
            logger.warning("Failed to save preferences for " + uuid + ": " + ex.getMessage());
        }
    }

    private Path playerFile(UUID uuid) {
        return playersDir.resolve(uuid + ".yml");
    }
}

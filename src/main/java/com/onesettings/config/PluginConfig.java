package com.onesettings.config;

import com.onesettings.model.PlayerPreferences;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.logging.Logger;

/**
 * Loads, validates, and clamps {@code config.yml}.
 */
public final class PluginConfig {

    private static final int MIN_EXPIRE_SECONDS = 5;
    private static final int MAX_EXPIRE_SECONDS = 600;
    private static final int MIN_COOLDOWN_SECONDS = 0;
    private static final int MAX_COOLDOWN_SECONDS = 300;

    private final Plugin plugin;
    private final Logger logger;

    private volatile PlayerPreferences defaults;
    private volatile int teleportExpireSeconds;
    private volatile int teleportCooldownSeconds;
    private volatile boolean debug;

    public PluginConfig(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.logger = plugin.getLogger();
        reload();
    }

    /**
     * Reloads {@code config.yml} from disk and clamps numeric settings to safe bounds.
     */
    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        boolean privateMessages = config.getBoolean("defaults.private-messages", true);
        boolean teleportRequests = config.getBoolean("defaults.teleport-requests", true);
        boolean playerVisibility = config.getBoolean("defaults.player-visibility", true);
        boolean publicChat = config.getBoolean("defaults.public-chat", true);
        boolean uiSounds = config.getBoolean("defaults.ui-sounds", true);
        this.defaults = new PlayerPreferences(
                privateMessages,
                teleportRequests,
                playerVisibility,
                publicChat,
                uiSounds
        );

        int rawExpire = config.getInt("teleport.expire-seconds", 60);
        int clampedExpire = clamp(rawExpire, MIN_EXPIRE_SECONDS, MAX_EXPIRE_SECONDS);
        if (clampedExpire != rawExpire) {
            logger.warning("config.yml 'teleport.expire-seconds' (" + rawExpire
                    + ") out of range [" + MIN_EXPIRE_SECONDS + ".." + MAX_EXPIRE_SECONDS
                    + "]; clamped to " + clampedExpire + ".");
        }
        this.teleportExpireSeconds = clampedExpire;

        int rawCooldown = config.getInt("teleport.cooldown-seconds", 10);
        int clampedCooldown = clamp(rawCooldown, MIN_COOLDOWN_SECONDS, MAX_COOLDOWN_SECONDS);
        if (clampedCooldown != rawCooldown) {
            logger.warning("config.yml 'teleport.cooldown-seconds' (" + rawCooldown
                    + ") out of range [" + MIN_COOLDOWN_SECONDS + ".." + MAX_COOLDOWN_SECONDS
                    + "]; clamped to " + clampedCooldown + ".");
        }
        this.teleportCooldownSeconds = clampedCooldown;

        this.debug = config.getBoolean("debug", false);
    }

    public PlayerPreferences defaults() {
        return defaults;
    }

    public int teleportExpireSeconds() {
        return teleportExpireSeconds;
    }

    public int teleportCooldownSeconds() {
        return teleportCooldownSeconds;
    }

    public boolean debug() {
        return debug;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

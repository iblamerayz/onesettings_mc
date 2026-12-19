package com.onesettings.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.onesettings.model.PlayerPreferences;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PluginConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsDefaultsAndClampsOutOfRangeValuesAndReloads() throws Exception {
        Path configPath = tempDir.resolve("config.yml");
        Files.writeString(configPath, """
            defaults:
              private-messages: false
              teleport-requests: true
              player-visibility: false
              public-chat: true
              ui-sounds: false
            teleport:
              expire-seconds: 1
              cooldown-seconds: 999
            debug: true
            """, StandardCharsets.UTF_8);

        AtomicReference<YamlConfiguration> backingConfig = new AtomicReference<>(
            YamlConfiguration.loadConfiguration(configPath.toFile())
        );
        Logger logger = Logger.getLogger("PluginConfigTest");

        Plugin plugin = (Plugin) Proxy.newProxyInstance(
            Plugin.class.getClassLoader(),
            new Class<?>[] { Plugin.class },
            (proxy, method, args) -> switch (method.getName()) {
                case "getLogger" -> logger;
                case "getConfig" -> backingConfig.get();
                case "reloadConfig" -> {
                    backingConfig.set(YamlConfiguration.loadConfiguration(configPath.toFile()));
                    yield null;
                }
                case "saveDefaultConfig" -> null;
                default -> null;
            }
        );

        PluginConfig config = new PluginConfig(plugin);
        assertEquals(new PlayerPreferences(false, true, false, true, false), config.defaults());
        assertEquals(5, config.teleportExpireSeconds());
        assertEquals(300, config.teleportCooldownSeconds());
        assertTrue(config.debug());

        Files.writeString(configPath, """
            defaults:
              private-messages: true
              teleport-requests: false
              player-visibility: true
              public-chat: false
              ui-sounds: true
            teleport:
              expire-seconds: 1200
              cooldown-seconds: -5
            debug: false
            """, StandardCharsets.UTF_8);

        config.reload();
        assertEquals(new PlayerPreferences(true, false, true, false, true), config.defaults());
        assertEquals(600, config.teleportExpireSeconds());
        assertEquals(0, config.teleportCooldownSeconds());
        assertFalse(config.debug());
    }
}

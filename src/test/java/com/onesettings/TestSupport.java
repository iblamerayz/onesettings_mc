package com.onesettings;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Lightweight JDK-proxy test doubles for Paper/Bukkit interfaces without requiring Mockito.
 */
public final class TestSupport {

    private static final String TEST_CONFIG_YML = """
        config-version: 1
        defaults:
          private-messages: true
          teleport-requests: true
          player-visibility: true
          public-chat: true
          ui-sounds: true
        teleport:
          expire-seconds: 60
          cooldown-seconds: 10
        debug: false
        """;

    private static final String TEST_MESSAGES_YML = """
        prefix: "<#7DD3FC>OneSettings</#7DD3FC> <gray>»</gray> "
        pm:
          sent: "To <target>: <message>"
          received: "From <sender>: <message>"
          disabled: "<target> has private messages disabled."
          no-reply: "Nobody to reply to."
          self: "Cannot message yourself."
          offline: "Player is offline."
          empty: "Message cannot be empty."
        tpa:
          sent: "Sent teleport request to <target> (<seconds>s)."
          received: "<sender> wants to teleport to you (<seconds>s)."
          accept-button: "[Accept]"
          deny-button: "[Deny]"
          accepted-sender: "<target> accepted your teleport request."
          accepted-target: "Accepted teleport request from <sender>."
          denied-sender: "<target> denied your teleport request."
          denied-target: "Denied teleport request from <sender>."
          disabled: "<target> has teleport requests disabled."
          already-pending: "Request already pending for <target>."
          cooldown: "Wait <seconds>s before sending another request."
          no-pending: "No pending teleport requests."
          not-found: "No pending request from <sender>."
          self: "Cannot teleport to yourself."
          offline: "Player is offline."
          teleport-failed: "Teleport could not be completed."
        """;

    private TestSupport() {}

    public static Plugin createTestPlugin(Path dataFolder) throws IOException {
        Files.createDirectories(dataFolder);
        Path configPath = dataFolder.resolve("config.yml");
        if (!Files.exists(configPath)) {
            Files.writeString(configPath, TEST_CONFIG_YML, StandardCharsets.UTF_8);
        }
        Path messagesPath = dataFolder.resolve("messages.yml");
        if (!Files.exists(messagesPath)) {
            Files.writeString(messagesPath, TEST_MESSAGES_YML, StandardCharsets.UTF_8);
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(configPath.toFile());
        Logger logger = Logger.getLogger("OneSettingsTest");

        return (Plugin) Proxy.newProxyInstance(
            Plugin.class.getClassLoader(),
            new Class<?>[] { Plugin.class },
            (proxy, method, args) -> switch (method.getName()) {
                case "getDataFolder" -> dataFolder.toFile();
                case "getDataPath" -> dataFolder;
                case "getLogger" -> logger;
                case "getConfig" -> config;
                case "getName" -> "OneSettings";
                case "isEnabled" -> true;
                case "getResource" -> {
                    String name = (String) args[0];
                    if ("config.yml".equals(name)) {
                        yield new ByteArrayInputStream(TEST_CONFIG_YML.getBytes(StandardCharsets.UTF_8));
                    }
                    if ("messages.yml".equals(name)) {
                        yield new ByteArrayInputStream(TEST_MESSAGES_YML.getBytes(StandardCharsets.UTF_8));
                    }
                    yield null;
                }
                case "saveDefaultConfig", "reloadConfig", "saveConfig", "saveResource" -> null;
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "TestPlugin";
                default -> defaultValue(method.getReturnType());
            }
        );
    }

    public record TestPlayerHandle(
        Player player,
        UUID uuid,
        String name,
        AtomicBoolean online,
        List<Component> messages,
        AtomicReference<Location> teleportedTo
    ) {}

    public static TestPlayerHandle createTestPlayer(
        UUID uuid,
        String name,
        Location location,
        List<Component> messages
    ) {
        AtomicBoolean online = new AtomicBoolean(true);
        AtomicReference<Location> teleportedTo = new AtomicReference<>();

        Player player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[] { Player.class },
            (proxy, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> uuid;
                case "getName" -> name;
                case "isOnline" -> online.get();
                case "getLocation" -> location;
                case "sendMessage" -> {
                    if (args != null && args.length > 0 && args[0] instanceof Component component) {
                        messages.add(component);
                    }
                    yield null;
                }
                case "teleportAsync" -> {
                    if (args != null && args.length > 0 && args[0] instanceof Location targetLoc) {
                        teleportedTo.set(targetLoc);
                    }
                    yield CompletableFuture.completedFuture(Boolean.TRUE);
                }
                case "playSound" -> null;
                case "equals" -> proxy == args[0];
                case "hashCode" -> uuid.hashCode();
                case "toString" -> "TestPlayer[" + name + "]";
                default -> defaultValue(method.getReturnType());
            }
        );

        return new TestPlayerHandle(player, uuid, name, online, messages, teleportedTo);
    }

    private static Object defaultValue(Class<?> returnType) {
        if (!returnType.isPrimitive()) {
            return null;
        }
        if (returnType == boolean.class) {
            return false;
        }
        if (returnType == int.class) {
            return 0;
        }
        if (returnType == long.class) {
            return 0L;
        }
        if (returnType == double.class) {
            return 0.0;
        }
        if (returnType == float.class) {
            return 0.0f;
        }
        return null;
    }
}

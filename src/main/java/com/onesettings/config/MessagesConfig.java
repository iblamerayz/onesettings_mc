package com.onesettings.config;

import com.onesettings.visual.Theme;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Loads {@code messages.yml} and formats MiniMessage components with escaped placeholders.
 */
public final class MessagesConfig {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final Plugin plugin;
    private final File file;
    private volatile YamlConfiguration config;

    public MessagesConfig(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.file = new File(plugin.getDataFolder(), "messages.yml");
        reload();
    }

    /**
     * Reloads {@code messages.yml} from disk, merging bundled defaults for missing keys.
     */
    public void reload() {
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        try (InputStream defaultStream = plugin.getResource("messages.yml")) {
            if (defaultStream != null) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defaultStream, StandardCharsets.UTF_8)
                );
                loaded.setDefaults(defaults);
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to load default messages.yml: " + ex.getMessage());
        }

        this.config = loaded;
    }

    /**
     * Returns the raw MiniMessage template for {@code key}, or {@code key} if absent.
     */
    public String raw(String key) {
        if (key == null) {
            return "";
        }
        YamlConfiguration current = this.config;
        String value = current != null ? current.getString(key) : null;
        return value != null ? value : key;
    }

    /**
     * Returns the parsed prefix component.
     */
    public Component prefix() {
        return Theme.parse(raw("prefix"));
    }

    /**
     * Formats {@code key} with alternating {@code placeholder, value} pairs, escaping all values.
     */
    public Component text(String key, String... placeholders) {
        String template = raw(key);
        if (template.isEmpty()) {
            return Component.empty();
        }
        if (placeholders == null || placeholders.length < 2) {
            return Theme.parse(template);
        }

        TagResolver.Builder builder = TagResolver.builder();
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            String placeholder = placeholders[i];
            if (placeholder == null || placeholder.isEmpty()) {
                continue;
            }
            String cleanKey = (placeholder.startsWith("<") && placeholder.endsWith(">") && placeholder.length() > 2)
                    ? placeholder.substring(1, placeholder.length() - 1)
                    : placeholder;
            String value = placeholders[i + 1] == null ? "" : placeholders[i + 1];
            builder.resolver(Placeholder.unparsed(cleanKey, value));
        }
        return MINI_MESSAGE.deserialize(template, builder.build());
    }

    /**
     * Formats {@code key} prepended with {@link #prefix()}.
     */
    public Component prefixed(String key, String... placeholders) {
        return prefix().append(text(key, placeholders));
    }
}

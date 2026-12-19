package com.onesettings.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.onesettings.TestSupport;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MessagesConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void placeholdersDoNotCollideOrInterpretMiniMessageTags() throws Exception {
        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        MessagesConfig messages = new MessagesConfig(plugin);

        Component rendered = messages.text(
            "pm.received",
            "sender", "<message>",
            "message", "<red>hello</red>"
        );

        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);
        assertEquals("From <message>: <red>hello</red>", plain);
    }

    @Test
    void handlesMissingKeyNullKeyAndPrefixed() throws Exception {
        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        MessagesConfig messages = new MessagesConfig(plugin);

        assertEquals("", messages.raw(null));
        assertEquals("missing.key", messages.raw("missing.key"));

        String prefixedPlain = PlainTextComponentSerializer.plainText().serialize(messages.prefixed("pm.self"));
        assertEquals("OneSettings » Cannot message yourself.", prefixedPlain);
    }

    @Test
    void parsesGuiLoreAndComponentResolvers() throws Exception {
        Files.writeString(
            tempDir.resolve("messages.yml"),
            """
            menu:
              toggle-status-line: "<#CBD5E1>Status: <status>"
              status-enabled-badge: "<#6EE7B7><bold>ENABLED</bold>"
              reset:
                lore:
                  - "<#94A3B8>Line one"
                  - ""
                  - "<#FDE68A>▸ Click"
            """,
            StandardCharsets.UTF_8
        );

        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        MessagesConfig messages = new MessagesConfig(plugin);

        List<Component> lore = messages.lore("menu.reset.lore");
        assertEquals(3, lore.size());
        assertEquals("Line one", PlainTextComponentSerializer.plainText().serialize(lore.get(0)));
        assertEquals(Component.empty(), lore.get(1));
        assertEquals("▸ Click", PlainTextComponentSerializer.plainText().serialize(lore.get(2)));

        Component statusLine = messages.text(
            "menu.toggle-status-line",
            Placeholder.component("status", messages.text("menu.status-enabled-badge"))
        );
        assertEquals("Status: ENABLED", PlainTextComponentSerializer.plainText().serialize(statusLine));
    }
}

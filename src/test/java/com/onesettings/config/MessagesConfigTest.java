package com.onesettings.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.onesettings.TestSupport;
import java.nio.file.Path;
import net.kyori.adventure.text.Component;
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
}

package com.onesettings.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class ThemeTest {

    @Test
    void escapeNeutralizesMiniMessageTags() {
        String malicious = "<red><click:run_command:/op evil>Click</click></red>";
        String escaped = Theme.escape(malicious);

        assertFalse(escaped.contains("<red>"));
        Component parsed = Theme.parse(escaped);
        String plain = PlainTextComponentSerializer.plainText().serialize(parsed);
        assertEquals(malicious, plain);
    }

    @Test
    void parseRendersMiniMessageFormattingToPlainText() {
        Component parsed = Theme.parse("<#7DD3FC>OneSettings</#7DD3FC> <gray>ready</gray>");
        String plain = PlainTextComponentSerializer.plainText().serialize(parsed);
        assertEquals("OneSettings ready", plain);
    }
}

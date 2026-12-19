package com.onesettings.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.onesettings.TestSupport;
import com.onesettings.TestSupport.TestPlayerHandle;
import com.onesettings.config.MessagesConfig;
import com.onesettings.config.PluginConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.storage.PreferenceStorage;
import com.onesettings.visual.VisualEffects;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PrivateMessageServiceTest {

    @TempDir
    Path tempDir;

    private PreferenceService preferenceService;
    private PrivateMessageService pmService;
    private TestPlayerHandle alice;
    private TestPlayerHandle bob;

    @BeforeEach
    void setUp() throws Exception {
        Plugin plugin = TestSupport.createTestPlugin(tempDir);
        PluginConfig pluginConfig = new PluginConfig(plugin);
        MessagesConfig messagesConfig = new MessagesConfig(plugin);
        VisualEffects visualEffects = new VisualEffects();

        PreferenceStorage inMemoryStorage = new PreferenceStorage() {
            @Override
            public CompletableFuture<PlayerPreferences> load(UUID playerId, PlayerPreferences defaults) {
                return CompletableFuture.completedFuture(defaults);
            }

            @Override
            public CompletableFuture<Void> save(UUID playerId, PlayerPreferences preferences) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public void flushAndClose() {}
        };

        preferenceService = new PreferenceService(inMemoryStorage, pluginConfig, Logger.getLogger("PmTest"));

        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        alice = TestSupport.createTestPlayer(aliceId, "Alice", new Location(null, 0, 64, 0), new ArrayList<>());
        bob = TestSupport.createTestPlayer(bobId, "Bob", new Location(null, 10, 64, 10), new ArrayList<>());

        Map<UUID, org.bukkit.entity.Player> online = Map.of(aliceId, alice.player(), bobId, bob.player());
        pmService = new PrivateMessageService(preferenceService, messagesConfig, visualEffects, online::get);
    }

    @Test
    void sendAndReplyDeliverMessagesWhenEnabled() {
        pmService.sendPrivateMessage(alice.player(), bob.player(), "hello bob");

        assertEquals(1, alice.messages().size());
        assertEquals(1, bob.messages().size());
        assertTrue(plain(bob.messages().getFirst()).contains("hello bob"));

        pmService.sendReply(bob.player(), "hey alice");

        assertEquals(2, alice.messages().size());
        assertEquals(2, bob.messages().size());
        assertTrue(plain(alice.messages().getLast()).contains("hey alice"));
    }

    @Test
    void disabledPrivateMessagesBlocksDirectAndReply() {
        pmService.sendPrivateMessage(alice.player(), bob.player(), "initial");
        int bobBefore = bob.messages().size();

        preferenceService.update(bob.uuid(), prefs -> prefs.withPrivateMessages(false));

        pmService.sendPrivateMessage(alice.player(), bob.player(), "blocked direct");
        pmService.sendReply(alice.player(), "blocked reply");

        assertEquals(bobBefore, bob.messages().size());
        assertTrue(plain(alice.messages().get(1)).contains("disabled"));
        assertTrue(plain(alice.messages().get(2)).contains("disabled"));
    }

    @Test
    void offlineTargetHandledForDirectAndReply() {
        pmService.sendPrivateMessage(alice.player(), bob.player(), "initial");
        int bobBefore = bob.messages().size();

        bob.online().set(false);

        pmService.sendPrivateMessage(alice.player(), bob.player(), "offline direct");
        pmService.sendReply(alice.player(), "offline reply");

        assertEquals(bobBefore, bob.messages().size());
        assertTrue(plain(alice.messages().get(1)).contains("offline"));
        assertTrue(plain(alice.messages().get(2)).contains("offline"));
    }

    @Test
    void clearPartnerRemovesReplyTarget() {
        pmService.sendPrivateMessage(alice.player(), bob.player(), "initial");
        pmService.clearPartner(bob.uuid());

        pmService.sendReply(alice.player(), "orphan reply");

        assertTrue(plain(alice.messages().getLast()).contains("Nobody to reply to"));
    }

    @Test
    void selfAndBlankMessagesAreRejected() {
        pmService.sendPrivateMessage(alice.player(), alice.player(), "hello self");
        assertTrue(plain(alice.messages().getLast()).contains("Cannot message yourself"));

        int bobBefore = bob.messages().size();
        pmService.sendPrivateMessage(alice.player(), bob.player(), "   ");
        pmService.sendPrivateMessage(alice.player(), bob.player(), null);

        assertEquals(bobBefore, bob.messages().size());
        assertTrue(plain(alice.messages().getLast()).contains("cannot be empty"));
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}

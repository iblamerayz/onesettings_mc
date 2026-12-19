package com.onesettings.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TeleportRequestServiceTest {

    @TempDir
    Path tempDir;

    private PreferenceService preferenceService;
    private TeleportRequestService tpaService;
    private AtomicLong clockMillis;
    private TestPlayerHandle alice;
    private TestPlayerHandle bob;
    private TestPlayerHandle charlie;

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

        preferenceService = new PreferenceService(inMemoryStorage, pluginConfig, Logger.getLogger("TpaTest"));
        clockMillis = new AtomicLong(1_000_000L);

        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        UUID charlieId = UUID.randomUUID();
        alice = TestSupport.createTestPlayer(aliceId, "Alice", new Location(null, 0, 64, 0), new ArrayList<>());
        bob = TestSupport.createTestPlayer(bobId, "Bob", new Location(null, 100, 70, 200), new ArrayList<>());
        charlie = TestSupport.createTestPlayer(charlieId, "Charlie", new Location(null, -50, 65, 50), new ArrayList<>());

        Map<UUID, org.bukkit.entity.Player> online = Map.of(
            aliceId, alice.player(),
            bobId, bob.player(),
            charlieId, charlie.player()
        );
        tpaService = new TeleportRequestService(
            preferenceService,
            pluginConfig,
            messagesConfig,
            visualEffects,
            online::get,
            clockMillis::get
        );
    }

    @Test
    void acceptTeleportsRequesterToTargetLocation() {
        tpaService.sendRequest(alice.player(), bob.player());

        assertEquals(List.of("Alice"), tpaService.getPendingRequesterNames(bob.uuid()));
        assertTrue(plain(bob.messages().getFirst()).contains("[Accept]"));
        assertTrue(plain(bob.messages().getFirst()).contains("[Deny]"));

        tpaService.acceptRequest(bob.player(), "Alice");

        assertEquals(bob.player().getLocation(), alice.teleportedTo().get());
        assertTrue(tpaService.getPendingRequesterNames(bob.uuid()).isEmpty());
    }

    @Test
    void requestExpiresAfterConfiguredDuration() {
        tpaService.sendRequest(alice.player(), bob.player());
        assertEquals(List.of("Alice"), tpaService.getPendingRequesterNames(bob.uuid()));

        clockMillis.addAndGet(61_000L);

        assertTrue(tpaService.getPendingRequesterNames(bob.uuid()).isEmpty());
        tpaService.acceptRequest(bob.player(), "Alice");
        assertNull(alice.teleportedTo().get());
    }

    @Test
    void cooldownBlocksRapidRequests() {
        tpaService.sendRequest(alice.player(), bob.player());
        tpaService.denyRequest(bob.player(), "Alice");

        clockMillis.addAndGet(5_000L);
        tpaService.sendRequest(alice.player(), charlie.player());
        assertTrue(tpaService.getPendingRequesterNames(charlie.uuid()).isEmpty());
        assertTrue(plain(alice.messages().getLast()).contains("Wait"));

        clockMillis.addAndGet(6_000L);
        tpaService.sendRequest(alice.player(), charlie.player());
        assertEquals(List.of("Alice"), tpaService.getPendingRequesterNames(charlie.uuid()));
    }

    @Test
    void dedupBlocksDuplicatePendingRequestPerPair() {
        tpaService.sendRequest(alice.player(), bob.player());

        clockMillis.addAndGet(15_000L);
        tpaService.sendRequest(alice.player(), bob.player());

        assertEquals(1, tpaService.getPendingRequesterNames(bob.uuid()).size());
        assertTrue(plain(alice.messages().getLast()).contains("already pending"));
    }

    @Test
    void disconnectClearsPendingRequests() {
        tpaService.sendRequest(alice.player(), bob.player());
        assertEquals(List.of("Alice"), tpaService.getPendingRequesterNames(bob.uuid()));

        tpaService.clearPlayer(alice.uuid());

        assertTrue(tpaService.getPendingRequesterNames(bob.uuid()).isEmpty());
    }

    @Test
    void disabledTeleportRequestsBlocksRequest() {
        preferenceService.update(bob.uuid(), prefs -> prefs.withTeleportRequests(false));

        tpaService.sendRequest(alice.player(), bob.player());

        assertTrue(tpaService.getPendingRequesterNames(bob.uuid()).isEmpty());
        assertTrue(plain(alice.messages().getLast()).contains("disabled"));
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}

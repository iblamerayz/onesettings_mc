package com.onesettings.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlayerPreferencesTest {

    @Test
    void recordStoresAllFiveFlags() {
        PlayerPreferences prefs = new PlayerPreferences(true, false, true, false, true);

        assertTrue(prefs.privateMessages());
        assertFalse(prefs.teleportRequests());
        assertTrue(prefs.playerVisibility());
        assertFalse(prefs.publicChat());
        assertTrue(prefs.uiSounds());
    }

    @Test
    void withMethodsReturnUpdatedCopiesWithoutMutatingOriginal() {
        PlayerPreferences original = new PlayerPreferences(true, true, true, true, true);

        PlayerPreferences noPm = original.withPrivateMessages(false);
        assertNotSame(original, noPm);
        assertFalse(noPm.privateMessages());
        assertTrue(noPm.teleportRequests());
        assertTrue(original.privateMessages());

        PlayerPreferences noTpa = original.withTeleportRequests(false);
        assertFalse(noTpa.teleportRequests());
        assertTrue(original.teleportRequests());

        PlayerPreferences noVis = original.withPlayerVisibility(false);
        assertFalse(noVis.playerVisibility());
        assertTrue(original.playerVisibility());

        PlayerPreferences noChat = original.withPublicChat(false);
        assertFalse(noChat.publicChat());
        assertTrue(original.publicChat());

        PlayerPreferences noSounds = original.withUiSounds(false);
        assertFalse(noSounds.uiSounds());
        assertTrue(original.uiSounds());

        assertEquals(new PlayerPreferences(true, true, true, true, true), original);
    }
}

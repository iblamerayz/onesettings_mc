package com.onesettings.model;

/**
 * Immutable player preference state.
 */
public record PlayerPreferences(
        boolean privateMessages,
        boolean teleportRequests,
        boolean playerVisibility,
        boolean publicChat,
        boolean uiSounds
) {
    /**
     * Returns a copy with {@code privateMessages} updated.
     */
    public PlayerPreferences withPrivateMessages(boolean privateMessages) {
        return new PlayerPreferences(privateMessages, teleportRequests, playerVisibility, publicChat, uiSounds);
    }

    /**
     * Returns a copy with {@code teleportRequests} updated.
     */
    public PlayerPreferences withTeleportRequests(boolean teleportRequests) {
        return new PlayerPreferences(privateMessages, teleportRequests, playerVisibility, publicChat, uiSounds);
    }

    /**
     * Returns a copy with {@code playerVisibility} updated.
     */
    public PlayerPreferences withPlayerVisibility(boolean playerVisibility) {
        return new PlayerPreferences(privateMessages, teleportRequests, playerVisibility, publicChat, uiSounds);
    }

    /**
     * Returns a copy with {@code publicChat} updated.
     */
    public PlayerPreferences withPublicChat(boolean publicChat) {
        return new PlayerPreferences(privateMessages, teleportRequests, playerVisibility, publicChat, uiSounds);
    }

    /**
     * Returns a copy with {@code uiSounds} updated.
     */
    public PlayerPreferences withUiSounds(boolean uiSounds) {
        return new PlayerPreferences(privateMessages, teleportRequests, playerVisibility, publicChat, uiSounds);
    }
}

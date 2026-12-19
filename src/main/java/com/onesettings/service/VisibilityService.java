package com.onesettings.service;

import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Applies per-viewer player visibility preferences on the main server thread.
 */
public final class VisibilityService {

    private final Plugin plugin;
    private final PreferenceService preferenceService;

    public VisibilityService(Plugin plugin, PreferenceService preferenceService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.preferenceService = Objects.requireNonNull(preferenceService, "preferenceService");
    }

    /**
     * Applies the viewer's player-visibility preference against all currently online players.
     * Must be called on the primary server thread.
     */
    public void applyForViewer(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        if (!viewer.isOnline()) {
            return;
        }
        boolean showPlayers = preferenceService.get(viewer.getUniqueId()).playerVisibility();
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.getUniqueId().equals(viewer.getUniqueId())) {
                continue;
            }
            if (showPlayers) {
                viewer.showPlayer(plugin, other);
            } else {
                viewer.hidePlayer(plugin, other);
            }
        }
    }

    /**
     * Synchronizes visibility for a newly joined player in both directions:
     * applies the joining player's preference to others, and applies every other
     * online player's preference to the joining player.
     * Must be called on the primary server thread.
     */
    public void applyOnJoin(Player joiningPlayer) {
        Objects.requireNonNull(joiningPlayer, "joiningPlayer");
        if (!joiningPlayer.isOnline()) {
            return;
        }
        applyForViewer(joiningPlayer);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.getUniqueId().equals(joiningPlayer.getUniqueId())) {
                continue;
            }
            boolean otherShowsPlayers = preferenceService.get(other.getUniqueId()).playerVisibility();
            if (otherShowsPlayers) {
                other.showPlayer(plugin, joiningPlayer);
            } else {
                other.hidePlayer(plugin, joiningPlayer);
            }
        }
    }
}

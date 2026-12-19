package com.onesettings.listener;

import com.onesettings.service.PreferenceService;
import com.onesettings.service.PrivateMessageService;
import com.onesettings.service.TeleportRequestService;
import com.onesettings.service.VisibilityService;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/**
 * Handles player join preference loading, visibility synchronization,
 * and player quit state cleanup.
 */
public final class PlayerLifecycleListener implements Listener {

    private final Plugin plugin;
    private final PreferenceService preferenceService;
    private final VisibilityService visibilityService;
    private final PrivateMessageService privateMessageService;
    private final TeleportRequestService teleportRequestService;

    public PlayerLifecycleListener(
        Plugin plugin,
        PreferenceService preferenceService,
        VisibilityService visibilityService,
        PrivateMessageService privateMessageService,
        TeleportRequestService teleportRequestService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.preferenceService = Objects.requireNonNull(preferenceService, "preferenceService");
        this.visibilityService = Objects.requireNonNull(visibilityService, "visibilityService");
        this.privateMessageService = Objects.requireNonNull(privateMessageService, "privateMessageService");
        this.teleportRequestService = Objects.requireNonNull(teleportRequestService, "teleportRequestService");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        preferenceService.loadPlayer(playerId).thenAccept(ignored -> {
            if (!plugin.isEnabled()) {
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!plugin.isEnabled()) {
                    return;
                }
                Player player = Bukkit.getPlayer(playerId);
                if (player != null && player.isOnline()) {
                    visibilityService.applyOnJoin(player);
                }
            });
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        privateMessageService.clearPartner(playerId);
        teleportRequestService.clearPlayer(playerId);
        preferenceService.unloadPlayer(playerId);
    }
}

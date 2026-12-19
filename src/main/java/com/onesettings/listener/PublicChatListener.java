package com.onesettings.listener;

import com.onesettings.service.PreferenceService;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Filters public chat recipients based on each viewer's public-chat preference.
 */
public final class PublicChatListener implements Listener {

    private final PreferenceService preferenceService;

    public PublicChatListener(PreferenceService preferenceService) {
        this.preferenceService = Objects.requireNonNull(preferenceService, "preferenceService");
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        UUID senderId = event.getPlayer().getUniqueId();
        event.viewers().removeIf(audience ->
            audience instanceof Player viewer
                && !viewer.getUniqueId().equals(senderId)
                && !preferenceService.get(viewer.getUniqueId()).publicChat()
        );
    }
}

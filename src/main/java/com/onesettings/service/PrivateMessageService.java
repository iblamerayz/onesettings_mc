package com.onesettings.service;

import com.onesettings.config.MessagesConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.VisualEffects;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Handles private messages (/msg) and replies (/reply) while respecting
 * per-player private message preferences and never logging message content.
 */
public final class PrivateMessageService {

    private final PreferenceService preferenceService;
    private final MessagesConfig messages;
    private final VisualEffects visualEffects;
    private final Function<UUID, Player> playerLookup;
    private final ConcurrentHashMap<UUID, UUID> lastPartner = new ConcurrentHashMap<>();

    public PrivateMessageService(
        PreferenceService preferenceService,
        MessagesConfig messages,
        VisualEffects visualEffects
    ) {
        this(preferenceService, messages, visualEffects, Bukkit::getPlayer);
    }

    PrivateMessageService(
        PreferenceService preferenceService,
        MessagesConfig messages,
        VisualEffects visualEffects,
        Function<UUID, Player> playerLookup
    ) {
        this.preferenceService = Objects.requireNonNull(preferenceService, "preferenceService");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.visualEffects = Objects.requireNonNull(visualEffects, "visualEffects");
        this.playerLookup = Objects.requireNonNull(playerLookup, "playerLookup");
    }

    /**
     * Sends a private message from {@code sender} to {@code target}.
     */
    public void sendPrivateMessage(Player sender, Player target, String msg) {
        Objects.requireNonNull(sender, "sender");
        boolean senderSounds = preferenceService.get(sender.getUniqueId()).uiSounds();

        if (target == null || !target.isOnline()) {
            sender.sendMessage(messages.prefixed("pm.offline", "target", target != null ? target.getName() : "player"));
            visualEffects.playError(sender, senderSounds);
            return;
        }

        if (sender.getUniqueId().equals(target.getUniqueId())) {
            sender.sendMessage(messages.prefixed("pm.self"));
            visualEffects.playError(sender, senderSounds);
            return;
        }

        if (msg == null || msg.isBlank()) {
            sender.sendMessage(messages.prefixed("pm.empty"));
            visualEffects.playError(sender, senderSounds);
            return;
        }

        PlayerPreferences targetPrefs = preferenceService.get(target.getUniqueId());
        if (!targetPrefs.privateMessages()) {
            sender.sendMessage(messages.prefixed("pm.disabled", "target", target.getName()));
            visualEffects.playError(sender, senderSounds);
            return;
        }

        lastPartner.put(sender.getUniqueId(), target.getUniqueId());
        lastPartner.put(target.getUniqueId(), sender.getUniqueId());

        sender.sendMessage(messages.prefixed("pm.sent", "target", target.getName(), "message", msg));
        target.sendMessage(messages.prefixed("pm.received", "sender", sender.getName(), "message", msg));

        visualEffects.playSuccess(sender, senderSounds);
        visualEffects.playClick(target, targetPrefs.uiSounds());
    }

    /**
     * Sends a reply to the sender's most recent private message partner.
     * Delegates to {@link #sendPrivateMessage} so disabled PM preferences cannot be bypassed.
     */
    public void sendReply(Player sender, String msg) {
        Objects.requireNonNull(sender, "sender");
        boolean senderSounds = preferenceService.get(sender.getUniqueId()).uiSounds();

        UUID partnerId = lastPartner.get(sender.getUniqueId());
        if (partnerId == null) {
            sender.sendMessage(messages.prefixed("pm.no-reply"));
            visualEffects.playError(sender, senderSounds);
            return;
        }

        Player target = playerLookup.apply(partnerId);
        if (target == null || !target.isOnline()) {
            sender.sendMessage(messages.prefixed("pm.offline", "target", target != null ? target.getName() : "player"));
            visualEffects.playError(sender, senderSounds);
            return;
        }

        sendPrivateMessage(sender, target, msg);
    }

    /**
     * Clears stored reply partner associations for a disconnecting player.
     */
    public void clearPartner(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        lastPartner.remove(playerId);
        lastPartner.values().removeIf(playerId::equals);
    }
}

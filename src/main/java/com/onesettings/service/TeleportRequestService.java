package com.onesettings.service;

import com.onesettings.config.MessagesConfig;
import com.onesettings.config.PluginConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import com.onesettings.visual.VisualEffects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Manages player teleport requests with preference checks, cooldowns,
 * per-pair deduplication, expiration, and clickable Adventure chat actions.
 */
public final class TeleportRequestService {

    private record TeleportRequest(
        UUID requesterId,
        String requesterName,
        UUID targetId,
        long expiresAtMillis
    ) {}

    private final Plugin plugin;
    private final PreferenceService preferenceService;
    private final PluginConfig pluginConfig;
    private final MessagesConfig messages;
    private final VisualEffects visualEffects;
    private final Function<UUID, Player> playerLookup;
    private final LongSupplier clockMillis;
    private final ConcurrentHashMap<UUID, Map<UUID, TeleportRequest>> pendingByTarget = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public TeleportRequestService(
        Plugin plugin,
        PreferenceService preferenceService,
        PluginConfig pluginConfig,
        MessagesConfig messages,
        VisualEffects visualEffects
    ) {
        this(
            Objects.requireNonNull(plugin, "plugin"),
            preferenceService,
            pluginConfig,
            messages,
            visualEffects,
            Bukkit::getPlayer,
            System::currentTimeMillis
        );
    }

    TeleportRequestService(
        PreferenceService preferenceService,
        PluginConfig pluginConfig,
        MessagesConfig messages,
        VisualEffects visualEffects,
        Function<UUID, Player> playerLookup,
        LongSupplier clockMillis
    ) {
        this(null, preferenceService, pluginConfig, messages, visualEffects, playerLookup, clockMillis);
    }

    private TeleportRequestService(
        Plugin plugin,
        PreferenceService preferenceService,
        PluginConfig pluginConfig,
        MessagesConfig messages,
        VisualEffects visualEffects,
        Function<UUID, Player> playerLookup,
        LongSupplier clockMillis
    ) {
        this.plugin = plugin;
        this.preferenceService = Objects.requireNonNull(preferenceService, "preferenceService");
        this.pluginConfig = Objects.requireNonNull(pluginConfig, "pluginConfig");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.visualEffects = Objects.requireNonNull(visualEffects, "visualEffects");
        this.playerLookup = Objects.requireNonNull(playerLookup, "playerLookup");
        this.clockMillis = Objects.requireNonNull(clockMillis, "clockMillis");
    }

    /**
     * Sends a teleport request from {@code requester} to {@code target}.
     */
    public void sendRequest(Player requester, Player target) {
        Objects.requireNonNull(requester, "requester");
        boolean requesterSounds = preferenceService.get(requester.getUniqueId()).uiSounds();

        if (target == null || !target.isOnline()) {
            requester.sendMessage(messages.prefixed("tpa.offline", "target", target != null ? target.getName() : "player"));
            visualEffects.playError(requester, requesterSounds);
            return;
        }

        if (requester.getUniqueId().equals(target.getUniqueId())) {
            requester.sendMessage(messages.prefixed("tpa.self"));
            visualEffects.playError(requester, requesterSounds);
            return;
        }

        PlayerPreferences targetPrefs = preferenceService.get(target.getUniqueId());
        if (!targetPrefs.teleportRequests()) {
            requester.sendMessage(messages.prefixed("tpa.disabled", "target", target.getName()));
            visualEffects.playError(requester, requesterSounds);
            return;
        }

        long now = clockMillis.getAsLong();
        Map<UUID, TeleportRequest> targetRequests = pendingByTarget.computeIfAbsent(
            target.getUniqueId(),
            ignored -> Collections.synchronizedMap(new LinkedHashMap<>())
        );

        synchronized (targetRequests) {
            pruneExpiredLocked(targetRequests, now);
            if (targetRequests.containsKey(requester.getUniqueId())) {
                requester.sendMessage(messages.prefixed("tpa.already-pending", "target", target.getName()));
                visualEffects.playError(requester, requesterSounds);
                return;
            }

            int cooldownSeconds = Math.max(0, pluginConfig.teleportCooldownSeconds());
            if (cooldownSeconds > 0) {
                Long lastSent = cooldowns.get(requester.getUniqueId());
                if (lastSent != null) {
                    long elapsedMillis = now - lastSent;
                    long cooldownMillis = cooldownSeconds * 1000L;
                    if (elapsedMillis < cooldownMillis) {
                        long remainingSeconds = (cooldownMillis - elapsedMillis + 999L) / 1000L;
                        requester.sendMessage(messages.prefixed("tpa.cooldown", "seconds", String.valueOf(remainingSeconds)));
                        visualEffects.playError(requester, requesterSounds);
                        return;
                    }
                }
            }

            int expireSeconds = Math.max(1, pluginConfig.teleportExpireSeconds());
            long expiresAt = now + expireSeconds * 1000L;
            TeleportRequest request = new TeleportRequest(
                requester.getUniqueId(),
                requester.getName(),
                target.getUniqueId(),
                expiresAt
            );
            targetRequests.put(requester.getUniqueId(), request);
            cooldowns.put(requester.getUniqueId(), now);

            requester.sendMessage(messages.prefixed(
                "tpa.sent",
                "target", target.getName(),
                "seconds", String.valueOf(expireSeconds)
            ));
            visualEffects.playSuccess(requester, requesterSounds);

            Component acceptButton = messages.text("tpa.accept-button")
                .clickEvent(ClickEvent.runCommand("/tpaccept " + requester.getName()))
                .hoverEvent(HoverEvent.showText(Theme.parse("<#6EE7B7>Click to accept</#6EE7B7>")));
            Component denyButton = messages.text("tpa.deny-button")
                .clickEvent(ClickEvent.runCommand("/tpdeny " + requester.getName()))
                .hoverEvent(HoverEvent.showText(Theme.parse("<#FCA5A5>Click to deny</#FCA5A5>")));

            Component notification = messages.prefixed(
                "tpa.received",
                "sender", requester.getName(),
                "seconds", String.valueOf(expireSeconds)
            ).append(Component.space()).append(acceptButton).append(Component.space()).append(denyButton);

            target.sendMessage(notification);
            visualEffects.playClick(target, targetPrefs.uiSounds());
        }
    }

    /**
     * Accepts a pending teleport request for {@code target} from {@code requesterName}
     * (or the most recent pending request if {@code requesterName} is null/blank).
     */
    public void acceptRequest(Player target, String requesterName) {
        Objects.requireNonNull(target, "target");
        boolean targetSounds = preferenceService.get(target.getUniqueId()).uiSounds();

        TeleportRequest request = pollRequest(target, requesterName, targetSounds);
        if (request == null) {
            return;
        }

        Player requester = playerLookup.apply(request.requesterId());
        if (requester == null || !requester.isOnline()) {
            target.sendMessage(messages.prefixed("tpa.offline", "target", request.requesterName()));
            visualEffects.playError(target, targetSounds);
            return;
        }

        requester.teleportAsync(target.getLocation()).thenAccept(success -> {
            Runnable notify = () -> {
                if (Boolean.TRUE.equals(success)) {
                    if (target.isOnline()) {
                        boolean currentTargetSounds = preferenceService.get(target.getUniqueId()).uiSounds();
                        target.sendMessage(messages.prefixed("tpa.accepted-target", "sender", requester.getName()));
                        visualEffects.playSuccess(target, currentTargetSounds);
                    }
                    if (requester.isOnline()) {
                        boolean requesterSounds = preferenceService.get(requester.getUniqueId()).uiSounds();
                        requester.sendMessage(messages.prefixed("tpa.accepted-sender", "target", target.getName()));
                        visualEffects.playSuccess(requester, requesterSounds);
                    }
                } else {
                    if (target.isOnline()) {
                        boolean currentTargetSounds = preferenceService.get(target.getUniqueId()).uiSounds();
                        target.sendMessage(messages.prefixed("tpa.teleport-failed"));
                        visualEffects.playError(target, currentTargetSounds);
                    }
                    if (requester.isOnline()) {
                        boolean requesterSounds = preferenceService.get(requester.getUniqueId()).uiSounds();
                        requester.sendMessage(messages.prefixed("tpa.teleport-failed"));
                        visualEffects.playError(requester, requesterSounds);
                    }
                }
            };
            if (plugin != null && Bukkit.getServer() != null && !Bukkit.isPrimaryThread() && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, notify);
            } else {
                notify.run();
            }
        });
    }

    /**
     * Denies a pending teleport request for {@code target} from {@code requesterName}
     * (or the most recent pending request if {@code requesterName} is null/blank).
     */
    public void denyRequest(Player target, String requesterName) {
        Objects.requireNonNull(target, "target");
        boolean targetSounds = preferenceService.get(target.getUniqueId()).uiSounds();

        TeleportRequest request = pollRequest(target, requesterName, targetSounds);
        if (request == null) {
            return;
        }

        target.sendMessage(messages.prefixed("tpa.denied-target", "sender", request.requesterName()));
        visualEffects.playClick(target, targetSounds);

        Player requester = playerLookup.apply(request.requesterId());
        if (requester != null && requester.isOnline()) {
            requester.sendMessage(messages.prefixed("tpa.denied-sender", "target", target.getName()));
            boolean requesterSounds = preferenceService.get(requester.getUniqueId()).uiSounds();
            visualEffects.playError(requester, requesterSounds);
        }
    }

    /**
     * Removes all pending requests involving {@code playerId}.
     * Cooldowns are intentionally preserved so relogging cannot bypass them.
     */
    public void clearPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        pendingByTarget.remove(playerId);
        pendingByTarget.forEach((ignored, requests) -> {
            synchronized (requests) {
                requests.remove(playerId);
            }
        });
    }

    /**
     * Returns the names of players with active (non-expired) requests to {@code targetId}.
     */
    public List<String> getPendingRequesterNames(UUID targetId) {
        Objects.requireNonNull(targetId, "targetId");
        Map<UUID, TeleportRequest> targetRequests = pendingByTarget.get(targetId);
        if (targetRequests == null) {
            return List.of();
        }
        long now = clockMillis.getAsLong();
        synchronized (targetRequests) {
            pruneExpiredLocked(targetRequests, now);
            List<String> names = new ArrayList<>(targetRequests.size());
            for (TeleportRequest request : targetRequests.values()) {
                names.add(request.requesterName());
            }
            return List.copyOf(names);
        }
    }

    private TeleportRequest pollRequest(Player target, String requesterName, boolean targetSounds) {
        Map<UUID, TeleportRequest> targetRequests = pendingByTarget.get(target.getUniqueId());
        if (targetRequests == null) {
            target.sendMessage(messages.prefixed("tpa.no-pending"));
            visualEffects.playError(target, targetSounds);
            return null;
        }

        long now = clockMillis.getAsLong();
        synchronized (targetRequests) {
            pruneExpiredLocked(targetRequests, now);
            if (targetRequests.isEmpty()) {
                target.sendMessage(messages.prefixed("tpa.no-pending"));
                visualEffects.playError(target, targetSounds);
                return null;
            }

            TeleportRequest match = null;
            if (requesterName == null || requesterName.isBlank()) {
                for (TeleportRequest req : targetRequests.values()) {
                    match = req;
                }
            } else {
                for (TeleportRequest req : targetRequests.values()) {
                    if (req.requesterName().equalsIgnoreCase(requesterName)) {
                        match = req;
                        break;
                    }
                }
                if (match == null) {
                    target.sendMessage(messages.prefixed("tpa.not-found", "sender", requesterName));
                    visualEffects.playError(target, targetSounds);
                    return null;
                }
            }

            targetRequests.remove(match.requesterId());
            return match;
        }
    }

    private static void pruneExpiredLocked(Map<UUID, TeleportRequest> targetRequests, long now) {
        targetRequests.values().removeIf(req -> req.expiresAtMillis() <= now);
    }
}

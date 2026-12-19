package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Handles {@code /tpaccept [player]}.
 */
public final class TpAcceptCommand implements TabExecutor {

    private static final String PERM_TPA = "onesettings.tpa";

    private final OneSettingsPlugin plugin;

    public TpAcceptCommand(@NotNull OneSettingsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Theme.parse("<#FCA5A5>Only players can accept teleport requests."));
            return true;
        }
        if (!player.hasPermission(PERM_TPA)) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FCA5A5>You do not have permission to accept teleport requests."));
            return true;
        }
        if (args.length > 1) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FDBA74>Usage: <#7DD3FC>/" + Theme.escape(label) + " [player]"));
            return true;
        }

        String requesterName = args.length == 1 ? args[0] : null;
        plugin.getTeleportRequestService().acceptRequest(player, requesterName);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length != 1 || !(sender instanceof Player player) || !player.hasPermission(PERM_TPA)) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        return plugin.getTeleportRequestService().getPendingRequesterNames(player.getUniqueId()).stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}

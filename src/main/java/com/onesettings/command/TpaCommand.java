package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Handles {@code /tpa <player>}.
 */
public final class TpaCommand implements TabExecutor {

    private static final String PERM_TPA = "onesettings.tpa";

    private final OneSettingsPlugin plugin;

    public TpaCommand(@NotNull OneSettingsPlugin plugin) {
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
            sender.sendMessage(Theme.parse("<#FCA5A5>Only players can send teleport requests."));
            return true;
        }
        if (!player.hasPermission(PERM_TPA)) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FCA5A5>You do not have permission to send teleport requests."));
            return true;
        }
        if (args.length != 1) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FDBA74>Usage: <#7DD3FC>/" + Theme.escape(label) + " <player>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FCA5A5>Player <#FDBA74>" + Theme.escape(args[0]) + " <#FCA5A5>is not online."));
            return true;
        }

        plugin.getTeleportRequestService().sendRequest(player, target);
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
        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> !online.getUniqueId().equals(player.getUniqueId()))
                .filter(player::canSee)
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}

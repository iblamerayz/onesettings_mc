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

/**
 * Handles {@code /reply <message>} (alias: {@code /r}).
 */
public final class ReplyCommand implements TabExecutor {

    private static final String PERM_MSG = "onesettings.msg";

    private final OneSettingsPlugin plugin;

    public ReplyCommand(@NotNull OneSettingsPlugin plugin) {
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
            sender.sendMessage(Theme.parse("<#FCA5A5>Only players can reply to private messages."));
            return true;
        }
        if (!player.hasPermission(PERM_MSG)) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FCA5A5>You do not have permission to send private messages."));
            return true;
        }
        if (args.length < 1) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
            player.sendMessage(Theme.parse("<#FDBA74>Usage: <#7DD3FC>/" + Theme.escape(label) + " <message>"));
            return true;
        }

        String message = String.join(" ", args);
        plugin.getPrivateMessageService().sendReply(player, message);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        return List.of();
    }
}

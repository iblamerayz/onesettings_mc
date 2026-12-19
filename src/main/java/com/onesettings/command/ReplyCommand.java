package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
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
            sender.sendMessage(plugin.getMessagesConfig().prefixed("general.player-only"));
            return true;
        }
        if (!player.hasPermission(PERM_MSG)) {
            CommandSupport.sendError(plugin, player, "general.no-permission");
            return true;
        }
        if (args.length < 1) {
            CommandSupport.sendError(plugin, player, "pm.reply-usage");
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

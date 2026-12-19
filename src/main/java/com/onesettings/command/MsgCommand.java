package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/**
 * Handles {@code /msg <player> <message>} (aliases: {@code /tell}, {@code /w}, {@code /pm}).
 */
public final class MsgCommand implements TabExecutor {

    private static final String PERM_MSG = "onesettings.msg";

    private final OneSettingsPlugin plugin;

    public MsgCommand(@NotNull OneSettingsPlugin plugin) {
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
        if (args.length < 2) {
            CommandSupport.sendError(plugin, player, "pm.usage");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            CommandSupport.sendError(plugin, player, "pm.offline", "target", args[0]);
            return true;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        plugin.getPrivateMessageService().sendPrivateMessage(player, target, message);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length != 1 || !(sender instanceof Player player) || !player.hasPermission(PERM_MSG)) {
            return List.of();
        }
        return CommandSupport.tabCompleteOnlinePlayers(player, args[0]);
    }
}

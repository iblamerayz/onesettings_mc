package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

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
            sender.sendMessage(plugin.getMessagesConfig().prefixed("general.player-only"));
            return true;
        }
        if (!player.hasPermission(PERM_TPA)) {
            CommandSupport.sendError(plugin, player, "general.no-permission");
            return true;
        }
        if (args.length != 1) {
            CommandSupport.sendError(plugin, player, "tpa.usage");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            CommandSupport.sendError(plugin, player, "tpa.offline", "target", args[0]);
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
        return CommandSupport.tabCompleteOnlinePlayers(player, args[0]);
    }
}

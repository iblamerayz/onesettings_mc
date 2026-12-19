package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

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
            sender.sendMessage(plugin.getMessagesConfig().prefixed("general.player-only"));
            return true;
        }
        if (!player.hasPermission(PERM_TPA)) {
            CommandSupport.sendError(plugin, player, "general.no-permission");
            return true;
        }
        if (args.length > 1) {
            CommandSupport.sendError(plugin, player, "tpa.accept-usage");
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
        return CommandSupport.tabCompletePendingRequesters(plugin, player, args[0]);
    }
}

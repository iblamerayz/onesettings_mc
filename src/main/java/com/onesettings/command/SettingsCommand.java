package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.gui.SettingsMenu;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Handles {@code /settings} and its subcommands ({@code help}, {@code reset}, {@code reload}).
 */
public final class SettingsCommand implements TabExecutor {

    private static final String PERM_USE = "onesettings.use";
    private static final String PERM_ADMIN = "onesettings.admin";

    private final OneSettingsPlugin plugin;

    public SettingsCommand(@NotNull OneSettingsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Theme.parse("<#FCA5A5>Only players can open the settings menu. Use /settings help or /settings reload."));
                return true;
            }
            if (!player.hasPermission(PERM_USE)) {
                sendNoPermission(player);
                return true;
            }
            SettingsMenu.open(plugin, player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> sendHelp(sender);
            case "reset" -> handleReset(sender);
            case "reload" -> handleReload(sender);
            default -> {
                if (sender instanceof Player player) {
                    PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
                    plugin.getVisualEffects().playError(player, prefs.uiSounds());
                }
                sender.sendMessage(Theme.parse("<#FCA5A5>Unknown subcommand. Try <#7DD3FC>/settings help<#FCA5A5>."));
            }
        }
        return true;
    }

    private void handleReset(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Theme.parse("<#FCA5A5>Only players can reset their personal settings."));
            return;
        }
        if (!player.hasPermission(PERM_USE)) {
            sendNoPermission(player);
            return;
        }

        plugin.getPreferenceService().resetToDefaults(player.getUniqueId());
        plugin.getVisibilityService().applyForViewer(player);
        PlayerPreferences updated = plugin.getPreferenceService().get(player.getUniqueId());
        plugin.getVisualEffects().playSuccess(player, updated.uiSounds());
        player.sendMessage(Theme.parse("<#6EE7B7>Your OneSettings preferences have been reset to server defaults."));
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sendNoPermission(sender);
            return;
        }

        plugin.reloadAll();
        if (sender instanceof Player player) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playSuccess(player, prefs.uiSounds());
        }
        sender.sendMessage(Theme.parse("<#6EE7B7>OneSettings configuration and messages reloaded."));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Theme.header("OneSettings Help"));
        sender.sendMessage(helpEntry(
                "/settings",
                "Open your personal settings menu",
                "/settings",
                true
        ));
        sender.sendMessage(helpEntry(
                "/settings reset",
                "Reset your settings to server defaults",
                "/settings reset",
                false
        ));
        sender.sendMessage(helpEntry(
                "/msg <player> <message>",
                "Send a private message",
                "/msg ",
                false
        ));
        sender.sendMessage(helpEntry(
                "/reply <message>",
                "Reply to your last message partner",
                "/reply ",
                false
        ));
        sender.sendMessage(helpEntry(
                "/tpa <player>",
                "Send a teleport request",
                "/tpa ",
                false
        ));
        sender.sendMessage(helpEntry(
                "/tpaccept [player]",
                "Accept a pending teleport request",
                "/tpaccept",
                true
        ));
        sender.sendMessage(helpEntry(
                "/tpdeny [player]",
                "Deny a pending teleport request",
                "/tpdeny",
                true
        ));
        if (sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(helpEntry(
                    "/settings reload",
                    "Reload config.yml and messages.yml",
                    "/settings reload",
                    true
            ));
        }
        sender.sendMessage(Theme.footer());
    }

    private static Component helpEntry(String cmdLabel, String description, String clickValue, boolean runOnClick) {
        ClickEvent clickEvent = runOnClick
                ? ClickEvent.runCommand(clickValue)
                : ClickEvent.suggestCommand(clickValue);
        Component hover = Theme.parse(runOnClick
                ? "<#7DD3FC>Click to run <#BAE6FD>" + Theme.escape(cmdLabel)
                : "<#7DD3FC>Click to fill <#BAE6FD>" + Theme.escape(cmdLabel));

        return Theme.parse("<#64748B>• <#7DD3FC>" + Theme.escape(cmdLabel) + " <#64748B>- <#CBD5E1>" + Theme.escape(description))
                .clickEvent(clickEvent)
                .hoverEvent(HoverEvent.showText(hover));
    }

    private void sendNoPermission(CommandSender sender) {
        if (sender instanceof Player player) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
        }
        sender.sendMessage(Theme.parse("<#FCA5A5>You do not have permission to use this command."));
    }

    @Override
    public @NotNull List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> suggestions = new ArrayList<>();
        if (sender.hasPermission(PERM_USE)) {
            if ("help".startsWith(prefix)) {
                suggestions.add("help");
            }
            if ("reset".startsWith(prefix)) {
                suggestions.add("reset");
            }
        }
        if (sender.hasPermission(PERM_ADMIN) && "reload".startsWith(prefix)) {
            suggestions.add("reload");
        }
        return suggestions;
    }
}

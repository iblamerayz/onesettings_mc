package com.onesettings.command;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.model.PlayerPreferences;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;

import java.util.List;
import java.util.Locale;

/**
 * Shared command error-feedback and tab-completion helpers.
 */
final class CommandSupport {

    private CommandSupport() {
    }

    static void sendError(OneSettingsPlugin plugin, CommandSender sender, String messageKey, String... placeholders) {
        if (sender instanceof Player player) {
            PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
            plugin.getVisualEffects().playError(player, prefs.uiSounds());
        }
        sender.sendMessage(plugin.getMessagesConfig().prefixed(messageKey, placeholders));
    }

    static List<String> tabCompleteOnlinePlayers(Player sender, String rawPrefix) {
        String prefix = rawPrefix.toLowerCase(Locale.ROOT);
        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> !online.getUniqueId().equals(sender.getUniqueId()))
                .filter(online -> !isVanished(online))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    static List<String> tabCompletePendingRequesters(OneSettingsPlugin plugin, Player target, String rawPrefix) {
        String prefix = rawPrefix.toLowerCase(Locale.ROOT);
        return plugin.getTeleportRequestService().getPendingRequesterNames(target.getUniqueId()).stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    private static boolean isVanished(Player target) {
        return target.getMetadata("vanished").stream().anyMatch(MetadataValue::asBoolean);
    }
}

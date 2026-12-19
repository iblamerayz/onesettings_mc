package com.onesettings.gui;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.config.MessagesConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Primary 54-slot player settings GUI for OneSettings.
 * Controls are bound strictly by slot index, never by item display name.
 */
public final class SettingsMenu extends MenuHolder {

    public static final int SIZE = 54;
    public static final int SLOT_IDENTITY = 4;
    public static final int SLOT_PRIVATE_MESSAGES = 20;
    public static final int SLOT_TELEPORT_REQUESTS = 21;
    public static final int SLOT_PLAYER_VISIBILITY = 22;
    public static final int SLOT_PUBLIC_CHAT = 23;
    public static final int SLOT_UI_SOUNDS = 24;
    public static final int SLOT_RESET_DEFAULTS = 31;
    public static final int SLOT_CLOSE = 49;

    private final OneSettingsPlugin plugin;
    private final Player player;

    public SettingsMenu(@NotNull OneSettingsPlugin plugin, @NotNull Player player) {
        super(SIZE, plugin.getMessagesConfig().text("menu.settings-title"));
        this.plugin = plugin;
        this.player = player;
        render();
    }

    public static void open(@NotNull OneSettingsPlugin plugin, @NotNull Player player) {
        open(plugin, player, true);
    }

    public static void open(@NotNull OneSettingsPlugin plugin, @NotNull Player player, boolean playOpenSound) {
        SettingsMenu menu = new SettingsMenu(plugin, player);
        PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
        player.openInventory(menu.getInventory());
        if (playOpenSound) {
            plugin.getVisualEffects().playOpen(player, prefs.uiSounds());
        }
    }

    public void render() {
        clearActions();
        renderBorder(SIZE, Material.CYAN_STAINED_GLASS_PANE);

        PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());

        setItem(SLOT_IDENTITY, createIdentityCard(prefs));

        renderToggle(
                SLOT_PRIVATE_MESSAGES,
                Material.WRITABLE_BOOK,
                "menu.toggles.private-messages",
                prefs.privateMessages(),
                p -> p.withPrivateMessages(!p.privateMessages()),
                false
        );

        renderToggle(
                SLOT_TELEPORT_REQUESTS,
                Material.ENDER_PEARL,
                "menu.toggles.teleport-requests",
                prefs.teleportRequests(),
                p -> p.withTeleportRequests(!p.teleportRequests()),
                false
        );

        renderToggle(
                SLOT_PLAYER_VISIBILITY,
                Material.ENDER_EYE,
                "menu.toggles.player-visibility",
                prefs.playerVisibility(),
                p -> p.withPlayerVisibility(!p.playerVisibility()),
                true
        );

        renderToggle(
                SLOT_PUBLIC_CHAT,
                Material.PAPER,
                "menu.toggles.public-chat",
                prefs.publicChat(),
                p -> p.withPublicChat(!p.publicChat()),
                false
        );

        renderToggle(
                SLOT_UI_SOUNDS,
                Material.NOTE_BLOCK,
                "menu.toggles.ui-sounds",
                prefs.uiSounds(),
                p -> p.withUiSounds(!p.uiSounds()),
                false
        );

        MessagesConfig messages = plugin.getMessagesConfig();
        setItem(
                SLOT_RESET_DEFAULTS,
                Theme.createItem(
                        Material.TNT,
                        messages.text("menu.reset.name"),
                        messages.lore("menu.reset.lore"),
                        false
                ),
                event -> {
                    PlayerPreferences current = plugin.getPreferenceService().get(player.getUniqueId());
                    plugin.getVisualEffects().playClick(player, current.uiSounds());
                    ConfirmationMenu.open(plugin, player);
                }
        );

        setItem(
                SLOT_CLOSE,
                Theme.createItem(
                        Material.BARRIER,
                        messages.text("menu.close.name"),
                        messages.lore("menu.close.lore"),
                        false
                ),
                event -> {
                    PlayerPreferences current = plugin.getPreferenceService().get(player.getUniqueId());
                    plugin.getVisualEffects().playClick(player, current.uiSounds());
                    player.closeInventory();
                }
        );
    }

    private ItemStack createIdentityCard(PlayerPreferences prefs) {
        MessagesConfig messages = plugin.getMessagesConfig();
        ItemStack head = Theme.createItem(
                Material.PLAYER_HEAD,
                messages.text("menu.identity.name", "player", player.getName()),
                List.of(
                        messages.text("menu.identity.subtitle"),
                        Component.empty(),
                        statusLine(messages, "menu.toggles.private-messages.label", prefs.privateMessages()),
                        statusLine(messages, "menu.toggles.teleport-requests.label", prefs.teleportRequests()),
                        statusLine(messages, "menu.toggles.player-visibility.label", prefs.playerVisibility()),
                        statusLine(messages, "menu.toggles.public-chat.label", prefs.publicChat()),
                        statusLine(messages, "menu.toggles.ui-sounds.label", prefs.uiSounds())
                ),
                false
        );
        if (head.getItemMeta() instanceof SkullMeta skullMeta) {
            skullMeta.setOwningPlayer(player);
            head.setItemMeta(skullMeta);
        }
        return head;
    }

    private void renderToggle(
            int slot,
            Material material,
            String messagePrefix,
            boolean enabled,
            UnaryOperator<PlayerPreferences> updater,
            boolean applyVisibility
    ) {
        MessagesConfig messages = plugin.getMessagesConfig();
        Component name = messages.text(messagePrefix + (enabled ? ".name-enabled" : ".name-disabled"));
        Component description = messages.text(messagePrefix + ".description");
        Component badge = messages.text(enabled ? "menu.status-enabled-badge" : "menu.status-disabled-badge");
        Component statusLine = messages.text("menu.toggle-status-line", Placeholder.component("status", badge));
        Component actionLine = messages.text("menu.toggle-action");

        ItemStack item = Theme.createItem(
                material,
                name,
                List.of(description, Component.empty(), statusLine, actionLine),
                enabled
        );

        setItem(slot, item, event -> {
            plugin.getPreferenceService().update(player.getUniqueId(), updater);
            PlayerPreferences updated = plugin.getPreferenceService().get(player.getUniqueId());
            if (applyVisibility) {
                plugin.getVisibilityService().applyForViewer(player);
            }
            boolean newState = switch (slot) {
                case SLOT_PRIVATE_MESSAGES -> updated.privateMessages();
                case SLOT_TELEPORT_REQUESTS -> updated.teleportRequests();
                case SLOT_PLAYER_VISIBILITY -> updated.playerVisibility();
                case SLOT_PUBLIC_CHAT -> updated.publicChat();
                case SLOT_UI_SOUNDS -> updated.uiSounds();
                default -> false;
            };
            plugin.getVisualEffects().playToggle(player, newState, updated.uiSounds());
            render();
        });
    }

    private static Component statusLine(MessagesConfig messages, String labelKey, boolean enabled) {
        String label = messages.raw(labelKey);
        Component status = messages.text(enabled ? "menu.status-enabled-label" : "menu.status-disabled-label");
        return messages.text(
                "menu.identity.status-line",
                Placeholder.unparsed("label", label),
                Placeholder.component("status", status)
        );
    }
}

package com.onesettings.gui;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import net.kyori.adventure.text.Component;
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
        super(SIZE, Theme.parse("<#7DD3FC><bold>OneSettings</bold> <#64748B>» <#CBD5E1>Preferences"));
        this.plugin = plugin;
        this.player = player;
        render();
    }

    public static void open(@NotNull OneSettingsPlugin plugin, @NotNull Player player) {
        SettingsMenu menu = new SettingsMenu(plugin, player);
        PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());
        player.openInventory(menu.getInventory());
        plugin.getVisualEffects().playOpen(player, prefs.uiSounds());
    }

    public void render() {
        clearActions();
        renderBorder();

        PlayerPreferences prefs = plugin.getPreferenceService().get(player.getUniqueId());

        setItem(SLOT_IDENTITY, createIdentityCard(prefs));

        renderToggle(
                SLOT_PRIVATE_MESSAGES,
                Material.WRITABLE_BOOK,
                "Private Messages",
                "Receive direct messages via /msg and /reply.",
                prefs.privateMessages(),
                p -> p.withPrivateMessages(!p.privateMessages()),
                false
        );

        renderToggle(
                SLOT_TELEPORT_REQUESTS,
                Material.ENDER_PEARL,
                "Teleport Requests",
                "Allow players to send you /tpa requests.",
                prefs.teleportRequests(),
                p -> p.withTeleportRequests(!p.teleportRequests()),
                false
        );

        renderToggle(
                SLOT_PLAYER_VISIBILITY,
                Material.ENDER_EYE,
                "Player Visibility",
                "Show other players around you in the world.",
                prefs.playerVisibility(),
                p -> p.withPlayerVisibility(!p.playerVisibility()),
                true
        );

        renderToggle(
                SLOT_PUBLIC_CHAT,
                Material.PAPER,
                "Public Chat",
                "Display global chat messages from other players.",
                prefs.publicChat(),
                p -> p.withPublicChat(!p.publicChat()),
                false
        );

        renderToggle(
                SLOT_UI_SOUNDS,
                Material.NOTE_BLOCK,
                "UI Sounds",
                "Play subtle feedback sounds in menus.",
                prefs.uiSounds(),
                p -> p.withUiSounds(!p.uiSounds()),
                false
        );

        setItem(
                SLOT_RESET_DEFAULTS,
                Theme.createItem(
                        Material.TNT,
                        Theme.parse("<#FDBA74><bold>Reset to Defaults</bold>"),
                        List.of(
                                Theme.parse("<#94A3B8>Restore all preferences to"),
                                Theme.parse("<#94A3B8>the server default values."),
                                Component.empty(),
                                Theme.parse("<#FDE68A>▸ Click to confirm")
                        ),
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
                        Theme.parse("<#FCA5A5><bold>Close</bold>"),
                        List.of(Theme.parse("<#94A3B8>Close the settings menu.")),
                        false
                ),
                event -> {
                    PlayerPreferences current = plugin.getPreferenceService().get(player.getUniqueId());
                    plugin.getVisualEffects().playClick(player, current.uiSounds());
                    player.closeInventory();
                }
        );
    }

    private void renderBorder() {
        ItemStack border = Theme.createItem(Material.CYAN_STAINED_GLASS_PANE, Component.empty(), List.of(), false);
        for (int slot = 0; slot < SIZE; slot++) {
            int row = slot / 9;
            int col = slot % 9;
            if (row == 0 || row == 5 || col == 0 || col == 8) {
                setItem(slot, border);
            } else {
                setItem(slot, null);
            }
        }
    }

    private ItemStack createIdentityCard(PlayerPreferences prefs) {
        String safeName = Theme.escape(player.getName());
        ItemStack head = Theme.createItem(
                Material.PLAYER_HEAD,
                Theme.parse("<#7DD3FC><bold>" + safeName + "</bold>"),
                List.of(
                        Theme.parse("<#94A3B8>Your active OneSettings profile"),
                        Component.empty(),
                        statusLine("Private Messages", prefs.privateMessages()),
                        statusLine("Teleport Requests", prefs.teleportRequests()),
                        statusLine("Player Visibility", prefs.playerVisibility()),
                        statusLine("Public Chat", prefs.publicChat()),
                        statusLine("UI Sounds", prefs.uiSounds())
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
            String label,
            String description,
            boolean enabled,
            UnaryOperator<PlayerPreferences> updater,
            boolean applyVisibility
    ) {
        String titleColor = enabled ? "<#6EE7B7>" : "<#FCA5A5>";
        String badge = enabled ? "<#6EE7B7><bold>ENABLED</bold>" : "<#FCA5A5><bold>DISABLED</bold>";

        ItemStack item = Theme.createItem(
                material,
                Theme.parse(titleColor + "<bold>" + label + "</bold>"),
                List.of(
                        Theme.parse("<#94A3B8>" + description),
                        Component.empty(),
                        Theme.parse("<#CBD5E1>Status: " + badge),
                        Theme.parse("<#FDE68A>▸ Click to toggle")
                ),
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

    private static Component statusLine(String label, boolean enabled) {
        String badge = enabled ? "<#6EE7B7>Enabled" : "<#FCA5A5>Disabled";
        return Theme.parse("<#64748B>• <#CBD5E1>" + label + ": " + badge);
    }
}

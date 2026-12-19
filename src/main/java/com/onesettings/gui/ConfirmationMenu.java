package com.onesettings.gui;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.config.MessagesConfig;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 54-slot confirmation modal for resetting a player's preferences to defaults.
 */
public final class ConfirmationMenu extends MenuHolder {

    public static final int SIZE = 54;
    public static final int SLOT_INFO = 13;
    public static final int SLOT_CONFIRM = 29;
    public static final int SLOT_CANCEL = 33;

    private final OneSettingsPlugin plugin;
    private final Player player;

    public ConfirmationMenu(@NotNull OneSettingsPlugin plugin, @NotNull Player player) {
        super(SIZE, plugin.getMessagesConfig().text("menu.confirm-title"));
        this.plugin = plugin;
        this.player = player;
        render();
    }

    public static void open(@NotNull OneSettingsPlugin plugin, @NotNull Player player) {
        ConfirmationMenu menu = new ConfirmationMenu(plugin, player);
        player.openInventory(menu.getInventory());
    }

    private void render() {
        clearActions();
        renderBorder(SIZE, Material.RED_STAINED_GLASS_PANE);

        MessagesConfig messages = plugin.getMessagesConfig();

        setItem(
                SLOT_INFO,
                Theme.createItem(
                        Material.TNT,
                        messages.text("menu.confirm.info-name"),
                        messages.lore("menu.confirm.info-lore"),
                        false
                )
        );

        setItem(
                SLOT_CONFIRM,
                Theme.createItem(
                        Material.LIME_CONCRETE,
                        messages.text("menu.confirm.confirm-name"),
                        messages.lore("menu.confirm.confirm-lore"),
                        false
                ),
                event -> {
                    plugin.getPreferenceService().resetToDefaults(player.getUniqueId());
                    plugin.getVisibilityService().applyForViewer(player);
                    PlayerPreferences updated = plugin.getPreferenceService().get(player.getUniqueId());
                    plugin.getVisualEffects().playSuccess(player, updated.uiSounds());
                    SettingsMenu.open(plugin, player, false);
                }
        );

        setItem(
                SLOT_CANCEL,
                Theme.createItem(
                        Material.RED_CONCRETE,
                        messages.text("menu.confirm.cancel-name"),
                        messages.lore("menu.confirm.cancel-lore"),
                        false
                ),
                event -> {
                    PlayerPreferences current = plugin.getPreferenceService().get(player.getUniqueId());
                    plugin.getVisualEffects().playClick(player, current.uiSounds());
                    SettingsMenu.open(plugin, player, false);
                }
        );
    }
}

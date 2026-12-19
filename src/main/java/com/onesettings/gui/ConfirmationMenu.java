package com.onesettings.gui;

import com.onesettings.OneSettingsPlugin;
import com.onesettings.model.PlayerPreferences;
import com.onesettings.visual.Theme;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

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
        super(SIZE, Theme.parse("<#FCA5A5><bold>Confirm Reset</bold> <#64748B>» <#CBD5E1>OneSettings"));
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

        setItem(
                SLOT_INFO,
                Theme.createItem(
                        Material.TNT,
                        Theme.parse("<#FDBA74><bold>Reset All Preferences?</bold>"),
                        List.of(
                                Theme.parse("<#94A3B8>This will restore all OneSettings"),
                                Theme.parse("<#94A3B8>toggles back to server defaults.")
                        ),
                        false
                )
        );

        setItem(
                SLOT_CONFIRM,
                Theme.createItem(
                        Material.LIME_CONCRETE,
                        Theme.parse("<#6EE7B7><bold>Confirm Reset</bold>"),
                        List.of(
                                Theme.parse("<#94A3B8>Reset all settings to defaults"),
                                Theme.parse("<#94A3B8>and return to the menu.")
                        ),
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
                        Theme.parse("<#FCA5A5><bold>Cancel</bold>"),
                        List.of(Theme.parse("<#94A3B8>Keep your current settings and go back.")),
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

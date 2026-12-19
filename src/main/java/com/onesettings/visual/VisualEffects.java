package com.onesettings.visual;

import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Plays subtle UI feedback sounds when enabled for a player.
 */
public final class VisualEffects {

    public void playClick(Player player, boolean soundEnabled) {
        play(player, soundEnabled, Sound.UI_BUTTON_CLICK, 0.5f, 1.1f);
    }

    public void playOpen(Player player, boolean soundEnabled) {
        play(player, soundEnabled, Sound.BLOCK_CHEST_OPEN, 0.45f, 1.25f);
    }

    public void playToggle(Player player, boolean newState, boolean soundEnabled) {
        if (newState) {
            play(player, soundEnabled, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.55f, 1.35f);
        } else {
            play(player, soundEnabled, Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.9f);
        }
    }

    public void playError(Player player, boolean soundEnabled) {
        play(player, soundEnabled, Sound.ENTITY_VILLAGER_NO, 0.55f, 1.1f);
    }

    public void playSuccess(Player player, boolean soundEnabled) {
        play(player, soundEnabled, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.55f, 1.2f);
    }

    private void play(Player player, boolean soundEnabled, Sound sound, float volume, float pitch) {
        if (!soundEnabled || player == null) {
            return;
        }
        player.playSound(player.getLocation(), sound, SoundCategory.PLAYERS, volume, pitch);
    }
}

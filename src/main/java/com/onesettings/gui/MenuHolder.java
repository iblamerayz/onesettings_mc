package com.onesettings.gui;

import com.onesettings.visual.Theme;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Base {@link InventoryHolder} for OneSettings menus with slot-based click routing.
 */
public abstract class MenuHolder implements InventoryHolder {

    protected final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> slotActions = new HashMap<>();

    protected MenuHolder(int size, @NotNull Component title) {
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    protected void setItem(int slot, @Nullable ItemStack item) {
        setItem(slot, item, null);
    }

    protected void setItem(int slot, @Nullable ItemStack item, @Nullable Consumer<InventoryClickEvent> action) {
        inventory.setItem(slot, item);
        if (action != null) {
            slotActions.put(slot, action);
        } else {
            slotActions.remove(slot);
        }
    }

    protected void clearActions() {
        slotActions.clear();
    }

    /**
     * Fills the outer perimeter of a chest menu with {@code borderMaterial} and clears interior slots.
     */
    protected void renderBorder(int size, @NotNull Material borderMaterial) {
        ItemStack border = Theme.createItem(borderMaterial, Component.empty(), List.of(), false);
        int lastRow = (size / 9) - 1;
        for (int slot = 0; slot < size; slot++) {
            int row = slot / 9;
            int col = slot % 9;
            if (row == 0 || row == lastRow || col == 0 || col == 8) {
                setItem(slot, border);
            } else {
                setItem(slot, null);
            }
        }
    }

    /**
     * Dispatches a verified top-inventory click to the action bound to {@code event.getRawSlot()}.
     */
    public void handleClick(@NotNull InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = slotActions.get(event.getRawSlot());
        if (action != null) {
            action.accept(event);
        }
    }

    /**
     * Called when a player closes this menu.
     */
    public void onClose(@NotNull Player player) {
        // Default no-op
    }
}

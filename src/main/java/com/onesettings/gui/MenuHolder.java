package com.onesettings.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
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

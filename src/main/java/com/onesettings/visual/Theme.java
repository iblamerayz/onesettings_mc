package com.onesettings.visual;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Shared pastel MiniMessage palette, formatting helpers, and GUI item builder.
 */
public final class Theme {

    public static final String SKY = "#7DD3FC";
    public static final String FROST = "#BAE6FD";
    public static final String LAVENDER = "#C4B5FD";
    public static final String MINT = "#6EE7B7";
    public static final String AMBER = "#FDE68A";
    public static final String PEACH = "#FDBA74";
    public static final String ROSE = "#FCA5A5";
    public static final String SLATE = "#CBD5E1";
    public static final String GRAY = "#94A3B8";
    public static final String DIVIDER = "#64748B";

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private Theme() {
    }

    /**
     * Parses a MiniMessage string into an Adventure {@link Component}.
     */
    public static Component parse(String miniMessage) {
        if (miniMessage == null || miniMessage.isEmpty()) {
            return Component.empty();
        }
        return MINI_MESSAGE.deserialize(miniMessage);
    }

    /**
     * Escapes MiniMessage tags in untrusted user input.
     */
    public static String escape(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        return MINI_MESSAGE.escapeTags(raw);
    }

    /**
     * Formats a section header line.
     */
    public static Component header(String title) {
        String safeTitle = title == null ? "" : title;
        return parse("<" + DIVIDER + ">⎯⎯⎯ <" + SKY + "><bold>" + safeTitle + "</bold></" + SKY + "> <" + DIVIDER + ">⎯⎯⎯");
    }

    /**
     * Formats a standard section footer divider.
     */
    public static Component footer() {
        return parse("<" + DIVIDER + ">⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯");
    }

    /**
     * Formats a bulleted list entry.
     */
    public static Component bullet(String text) {
        String safeText = text == null ? "" : text;
        return parse("<" + DIVIDER + ">• <" + SLATE + ">" + safeText);
    }

    /**
     * Formats an action hint line.
     */
    public static Component action(String label) {
        String safeLabel = label == null ? "" : label;
        return parse("<" + LAVENDER + ">▸ " + safeLabel);
    }

    /**
     * Creates a GUI {@link ItemStack} with non-italic display name/lore, hidden flags, and optional glint.
     */
    public static ItemStack createItem(Material material, Component name, List<Component> lore, boolean glint) {
        Objects.requireNonNull(material, "material");
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        if (name != null) {
            meta.displayName(stripItalic(name));
        }

        if (lore != null && !lore.isEmpty()) {
            List<Component> formattedLore = new ArrayList<>(lore.size());
            for (Component line : lore) {
                formattedLore.add(line == null ? Component.empty() : stripItalic(line));
            }
            meta.lore(formattedLore);
        }

        meta.addItemFlags(
                ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_ADDITIONAL_TOOLTIP,
                ItemFlag.HIDE_ENCHANTS
        );

        if (glint) {
            meta.setEnchantmentGlintOverride(true);
        }

        item.setItemMeta(meta);
        return item;
    }

    private static Component stripItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}

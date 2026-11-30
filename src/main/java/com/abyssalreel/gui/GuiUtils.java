package com.abyssalreel.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * Shared GUI item & border builders for consistent Geyser/Bedrock-safe chest menus.
 */
public final class GuiUtils {

    private GuiUtils() {}

    public static ItemStack filler(Material material) {
        ItemStack pane = new ItemStack(material);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.text(" "));
        pane.setItemMeta(meta);
        return pane;
    }

    public static ItemStack button(Material material, Component title, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(title.decoration(TextDecoration.ITALIC, false));
        if (lore != null && !lore.isEmpty()) {
            meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    public static void fillBorder(Inventory inv, Material borderMaterial) {
        ItemStack pane = filler(borderMaterial);
        int size = inv.getSize();
        int rows = size / 9;
        for (int i = 0; i < 9; i++) {
            inv.setItem(i, pane);
            if (rows > 1) {
                inv.setItem((rows - 1) * 9 + i, pane);
            }
        }
        for (int r = 1; r < rows - 1; r++) {
            inv.setItem(r * 9, pane);
            inv.setItem(r * 9 + 8, pane);
        }
    }

    public static ItemStack backButton() {
        return button(
                Material.ARROW,
                Component.text("Back to Main Menu", NamedTextColor.YELLOW, TextDecoration.BOLD),
                List.of(Component.text("Click to return", NamedTextColor.GRAY))
        );
    }
}

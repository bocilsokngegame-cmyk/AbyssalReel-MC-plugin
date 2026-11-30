package com.abyssalreel.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * Custom InventoryHolder routing GUI clicks safely without title-string spoofing.
 */
public abstract class AbyssalGuiHolder implements InventoryHolder {

    private Inventory inventory;

    protected void bindInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public abstract void onClick(InventoryClickEvent event);
}

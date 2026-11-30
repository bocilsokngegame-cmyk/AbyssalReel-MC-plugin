package com.abyssalreel.gui;

import com.abyssalreel.database.model.ShopItemRecord.ShopItemType;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.shop.ShopItem;
import com.abyssalreel.shop.ShopManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Paginated, filterable Fish Token Shop GUI supporting Rods, Baits, Enchants, and Limited Custom Items.
 */
public final class ShopGui extends AbyssalGuiHolder {

    private static final int PAGE_SIZE = 28;

    private final Player player;
    private final GuiManager guiManager;
    private final ShopManager shopManager;
    private final TokenManager tokenManager;
    private final ShopItemType filter;
    private final int page;
    private final Map<Integer, ShopItem> slotMap = new HashMap<>();

    public ShopGui(
            Player player,
            GuiManager guiManager,
            ShopManager shopManager,
            TokenManager tokenManager,
            ShopItemType filter,
            int page
    ) {
        this.player = player;
        this.guiManager = guiManager;
        this.shopManager = shopManager;
        this.tokenManager = tokenManager;
        this.filter = filter;
        this.page = Math.max(0, page);
        Inventory inv = Bukkit.createInventory(this, 54,
                Component.text("Fish Token Shop", NamedTextColor.DARK_GREEN, TextDecoration.BOLD));
        bindInventory(inv);
        populate();
    }

    private void populate() {
        Inventory inv = getInventory();
        inv.clear();
        slotMap.clear();
        GuiUtils.fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE);

        // Top Filter Row
        inv.setItem(1, filterButton("All", null, Material.NETHER_STAR));
        inv.setItem(2, filterButton("Rods", ShopItemType.ROD, Material.FISHING_ROD));
        inv.setItem(3, filterButton("Baits (10x)", ShopItemType.BAIT, Material.GLOW_BERRIES));
        inv.setItem(4, filterButton("Enchants", ShopItemType.ENCHANT, Material.ENCHANTED_BOOK));
        inv.setItem(5, filterButton("Limited / Custom", ShopItemType.CUSTOM, Material.CHEST));
        inv.setItem(7, GuiUtils.button(
                Material.SUNFLOWER,
                Component.text("Your Balance", NamedTextColor.GOLD, TextDecoration.BOLD),
                List.of(Component.text(TokenManager.format(tokenManager.getTokens(player.getUniqueId())), NamedTextColor.YELLOW))
        ));

        List<ShopItem> items = shopManager.getVisibleItems(filter);
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) PAGE_SIZE));
        int currentPage = Math.min(page, totalPages - 1);
        int start = currentPage * PAGE_SIZE;

        int slot = 10;
        for (int i = start; i < Math.min(items.size(), start + PAGE_SIZE); i++) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            ShopItem shopItem = items.get(i);
            Optional<ItemStack> displayOpt = shopManager.resolveDisplayItem(shopItem);
            if (displayOpt.isEmpty()) {
                continue;
            }
            ItemStack icon = buildShopIcon(displayOpt.get().clone(), shopItem);
            inv.setItem(slot, icon);
            slotMap.put(slot, shopItem);
            slot++;
        }

        inv.setItem(45, GuiUtils.backButton());
        if (currentPage > 0) {
            inv.setItem(48, GuiUtils.button(Material.PAPER,
                    Component.text("Previous Page", NamedTextColor.YELLOW), List.of()));
        }
        inv.setItem(49, GuiUtils.button(Material.COMPASS,
                Component.text("Page " + (currentPage + 1) + "/" + totalPages, NamedTextColor.AQUA), List.of()));
        if (currentPage < totalPages - 1) {
            inv.setItem(50, GuiUtils.button(Material.PAPER,
                    Component.text("Next Page", NamedTextColor.YELLOW), List.of()));
        }
    }

    private ItemStack filterButton(String label, ShopItemType type, Material mat) {
        boolean active = this.filter == type;
        return GuiUtils.button(
                mat,
                Component.text((active ? "[Active] " : "") + label,
                        active ? NamedTextColor.GREEN : NamedTextColor.WHITE, TextDecoration.BOLD),
                List.of(Component.text("Filter by " + label, NamedTextColor.GRAY))
        );
    }

    private ItemStack buildShopIcon(ItemStack icon, ShopItem shopItem) {
        ItemMeta meta = icon.getItemMeta();
        List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Price: ", NamedTextColor.GRAY)
                .append(Component.text(TokenManager.format(shopItem.price()), NamedTextColor.GOLD))
                .decoration(TextDecoration.ITALIC, false));

        if (shopItem.globalStock() >= 0) {
            lore.add(Component.text("Global Stock: ", NamedTextColor.GRAY)
                    .append(Component.text(shopItem.globalStock() + "/" + shopItem.maxGlobalStock(),
                            shopItem.globalStock() > 0 ? NamedTextColor.AQUA : NamedTextColor.RED))
                    .decoration(TextDecoration.ITALIC, false));
        }
        if (shopItem.playerLimit() >= 0) {
            int remaining = shopManager.getRemainingPlayerLimit(player, shopItem);
            lore.add(Component.text("Your Limit Remaining: ", NamedTextColor.GRAY)
                    .append(Component.text(remaining + "/" + shopItem.playerLimit(),
                            remaining > 0 ? NamedTextColor.YELLOW : NamedTextColor.RED))
                    .decoration(TextDecoration.ITALIC, false));
        }
        lore.add(Component.text("Click to Purchase", NamedTextColor.GREEN, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    @Override
    public void onClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        switch (raw) {
            case 1 -> guiManager.openShop(player, null, 0);
            case 2 -> guiManager.openShop(player, ShopItemType.ROD, 0);
            case 3 -> guiManager.openShop(player, ShopItemType.BAIT, 0);
            case 4 -> guiManager.openShop(player, ShopItemType.ENCHANT, 0);
            case 5 -> guiManager.openShop(player, ShopItemType.CUSTOM, 0);
            case 45 -> guiManager.openMainMenu(player);
            case 48 -> {
                if (page > 0 && event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.PAPER) {
                    guiManager.openShop(player, filter, page - 1);
                }
            }
            case 50 -> {
                if (event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.PAPER) {
                    guiManager.openShop(player, filter, page + 1);
                }
            }
            default -> {
                ShopItem clicked = slotMap.get(raw);
                if (clicked == null) {
                    return;
                }
                ShopManager.PurchaseResult result = shopManager.purchaseItem(player, clicked.shopId());
                if (result.success()) {
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
                    player.sendMessage(Component.text("[Shop] ", NamedTextColor.GREEN, TextDecoration.BOLD)
                            .append(Component.text(result.message(), NamedTextColor.WHITE)));
                    populate();
                } else {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                    player.sendMessage(Component.text("[Shop] ", NamedTextColor.RED, TextDecoration.BOLD)
                            .append(Component.text(result.message(), NamedTextColor.GRAY)));
                }
            }
        }
    }
}

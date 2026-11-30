package com.abyssalreel.gui;

import com.abyssalreel.database.model.ShopItemRecord.ShopItemType;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.OverrideRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.database.repository.ShopRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.fishing.PlayerControlManager;
import com.abyssalreel.fishing.boss.MythicalBossManager;
import com.abyssalreel.hooks.PlatformHookManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.factory.PDCKeys;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import com.abyssalreel.items.registry.RodManager;
import com.abyssalreel.shop.ShopManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

/**
 * Central GUI opener and secure InventoryClick/Drag event router.
 */
public final class GuiManager implements Listener {

    private final Plugin plugin;
    private final PDCKeys keys;
    private final PlatformHookManager hooks;
    private final PlayerRepository playerRepository;
    private final JournalRepository journalRepository;
    private final ShopRepository shopRepository;
    private final OverrideRepository overrideRepository;
    private final TokenManager tokenManager;
    private final ShopManager shopManager;
    private final AbyssalItemFactory itemFactory;
    private final RodManager rodManager;
    private final BaitManager baitManager;
    private final EnchantManager enchantManager;
    private final FishManager fishManager;
    private final PlayerControlManager controlManager;
    private final MythicalBossManager bossManager;

    public GuiManager(
            Plugin plugin,
            PDCKeys keys,
            PlatformHookManager hooks,
            PlayerRepository playerRepository,
            JournalRepository journalRepository,
            ShopRepository shopRepository,
            OverrideRepository overrideRepository,
            TokenManager tokenManager,
            ShopManager shopManager,
            AbyssalItemFactory itemFactory,
            RodManager rodManager,
            BaitManager baitManager,
            EnchantManager enchantManager,
            FishManager fishManager,
            PlayerControlManager controlManager,
            MythicalBossManager bossManager
    ) {
        this.plugin = plugin;
        this.keys = keys;
        this.hooks = hooks;
        this.playerRepository = playerRepository;
        this.journalRepository = journalRepository;
        this.shopRepository = shopRepository;
        this.overrideRepository = overrideRepository;
        this.tokenManager = tokenManager;
        this.shopManager = shopManager;
        this.itemFactory = itemFactory;
        this.rodManager = rodManager;
        this.baitManager = baitManager;
        this.enchantManager = enchantManager;
        this.fishManager = fishManager;
        this.controlManager = controlManager;
        this.bossManager = bossManager;
    }

    public Plugin plugin() {
        return plugin;
    }

    public void openMainMenu(Player player) {
        player.openInventory(new MainMenuGui(
                player, this, tokenManager, playerRepository, journalRepository, fishManager, controlManager, hooks
        ).getInventory());
    }

    public void openShop(Player player, ShopItemType filter, int page) {
        player.openInventory(new ShopGui(
                player, this, shopManager, tokenManager, filter, page
        ).getInventory());
    }

    public void openSell(Player player) {
        player.openInventory(new SellGui(
                player, this, itemFactory, tokenManager, playerRepository
        ).getInventory());
    }

    public void openBestiary(Player player, int page) {
        player.openInventory(new BestiaryGui(
                player, this, fishManager, journalRepository, page
        ).getInventory());
    }

    public void openBait(Player player) {
        player.openInventory(new BaitGui(
                player, this, keys, itemFactory, baitManager, enchantManager
        ).getInventory());
    }

    public void openAdminMenu(Player player) {
        openAdminMenu(player, AdminMenuGui.View.HOME, 0);
    }

    public void openAdminMenu(Player player, AdminMenuGui.View view, int page) {
        player.openInventory(new AdminMenuGui(
                player, this, hooks, overrideRepository, shopRepository, shopManager,
                enchantManager, fishManager, rodManager, baitManager, itemFactory, bossManager, view, page
        ).getInventory());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof AbyssalGuiHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != null && event.getClickedInventory().equals(top)) {
            holder.onClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof AbyssalGuiHolder) {
            event.setCancelled(true);
        }
    }
}

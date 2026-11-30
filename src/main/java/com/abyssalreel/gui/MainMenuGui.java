package com.abyssalreel.gui;

import com.abyssalreel.database.model.PlayerProfile;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.fishing.PlayerControlManager;
import com.abyssalreel.hooks.PermissionNodes;
import com.abyssalreel.hooks.PlatformHookManager;
import com.abyssalreel.items.registry.FishManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.util.List;

/**
 * Main /fish hub GUI linking Shop, Sell, Bestiary, Bait/Enchants, Controls, and Admin Panel.
 */
public final class MainMenuGui extends AbyssalGuiHolder {

    private final Player player;
    private final GuiManager guiManager;
    private final TokenManager tokenManager;
    private final PlayerRepository playerRepository;
    private final JournalRepository journalRepository;
    private final FishManager fishManager;
    private final PlayerControlManager controlManager;
    private final PlatformHookManager hooks;

    public MainMenuGui(
            Player player,
            GuiManager guiManager,
            TokenManager tokenManager,
            PlayerRepository playerRepository,
            JournalRepository journalRepository,
            FishManager fishManager,
            PlayerControlManager controlManager,
            PlatformHookManager hooks
    ) {
        this.player = player;
        this.guiManager = guiManager;
        this.tokenManager = tokenManager;
        this.playerRepository = playerRepository;
        this.journalRepository = journalRepository;
        this.fishManager = fishManager;
        this.controlManager = controlManager;
        this.hooks = hooks;
        Inventory inv = Bukkit.createInventory(this, 27,
                Component.text("AbyssalReel Menu", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
        bindInventory(inv);
        populate();
    }

    private void populate() {
        Inventory inv = getInventory();
        GuiUtils.fillBorder(inv, Material.CYAN_STAINED_GLASS_PANE);

        long tokens = tokenManager.getTokens(player.getUniqueId());
        long caught = playerRepository.getCached(player.getUniqueId()).map(PlayerProfile::totalCaught).orElse(0L);
        int unlocked = journalRepository.getCachedJournal(player.getUniqueId()).size();
        int totalSpecies = fishManager.getAllFish().size();

        inv.setItem(4, GuiUtils.button(
                Material.HEART_OF_THE_SEA,
                Component.text(player.getName() + "'s Angler Profile", NamedTextColor.AQUA, TextDecoration.BOLD),
                List.of(
                        Component.text("Fish Tokens: ", NamedTextColor.GRAY).append(Component.text(TokenManager.format(tokens), NamedTextColor.GOLD)),
                        Component.text("Total Caught: ", NamedTextColor.GRAY).append(Component.text(caught, NamedTextColor.WHITE)),
                        Component.text("Bestiary: ", NamedTextColor.GRAY).append(Component.text(unlocked + "/" + totalSpecies, NamedTextColor.GREEN)),
                        Component.text("Client: ", NamedTextColor.GRAY).append(Component.text(hooks.floodgate().getClientPlatformLabel(player), NamedTextColor.AQUA))
                )
        ));

        inv.setItem(10, GuiUtils.button(
                Material.EMERALD,
                Component.text("Fish Token Shop", NamedTextColor.GREEN, TextDecoration.BOLD),
                List.of(Component.text("Buy 26 Rods, 7 Baits & Enchant Books", NamedTextColor.GRAY))
        ));

        inv.setItem(12, GuiUtils.button(
                Material.GOLD_INGOT,
                Component.text("Sell Fish", NamedTextColor.GOLD, TextDecoration.BOLD),
                List.of(Component.text("Convert caught fish into Fish Tokens", NamedTextColor.GRAY))
        ));

        inv.setItem(14, GuiUtils.button(
                Material.BOOK,
                Component.text("Bestiary / Journal", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD),
                List.of(Component.text("View discovered species & weight records", NamedTextColor.GRAY))
        ));

        inv.setItem(16, GuiUtils.button(
                Material.GLOW_BERRIES,
                Component.text("Attach Bait & Enchants", NamedTextColor.YELLOW, TextDecoration.BOLD),
                List.of(Component.text("Attach bait or enchant books to your Rod", NamedTextColor.GRAY))
        ));

        inv.setItem(22, GuiUtils.button(
                Material.LEVER,
                Component.text("Reeling Controls", NamedTextColor.AQUA, TextDecoration.BOLD),
                List.of(
                        Component.text("Active: " + controlManager.getControlMode(player).displayName(), NamedTextColor.WHITE),
                        Component.text("Click to cycle PC/Mobile mode", NamedTextColor.DARK_GRAY)
                )
        ));

        if (hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_SHOP)
                || hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_RARITY)
                || hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_ALL)) {
            inv.setItem(26, GuiUtils.button(
                    Material.COMMAND_BLOCK,
                    Component.text("Admin Control Panel", NamedTextColor.RED, TextDecoration.BOLD),
                    List.of(Component.text("Live edit Shop, Rarities, Fish & Bosses", NamedTextColor.GRAY))
            ));
        }
    }

    @Override
    public void onClick(InventoryClickEvent event) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
        switch (event.getRawSlot()) {
            case 10 -> guiManager.openShop(player, null, 0);
            case 12 -> guiManager.openSell(player);
            case 14 -> guiManager.openBestiary(player, 0);
            case 16 -> guiManager.openBait(player);
            case 22 -> {
                controlManager.cycleControlMode(player);
                populate();
            }
            case 26 -> {
                if (hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_SHOP)
                        || hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_RARITY)
                        || hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_ALL)) {
                    guiManager.openAdminMenu(player);
                }
            }
            default -> { }
        }
    }
}

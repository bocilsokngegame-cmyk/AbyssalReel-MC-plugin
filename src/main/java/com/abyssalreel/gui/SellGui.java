package com.abyssalreel.gui;

import com.abyssalreel.database.model.PlayerProfile;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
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
import org.bukkit.inventory.PlayerInventory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interactive Fish Sell GUI allowing single-stack selling, Sell All, and Auto-Sell toggle.
 */
public final class SellGui extends AbyssalGuiHolder {

    private final Player player;
    private final GuiManager guiManager;
    private final AbyssalItemFactory itemFactory;
    private final TokenManager tokenManager;
    private final PlayerRepository playerRepository;
    private final Map<Integer, Integer> guiSlotToInvSlot = new HashMap<>();

    public SellGui(
            Player player,
            GuiManager guiManager,
            AbyssalItemFactory itemFactory,
            TokenManager tokenManager,
            PlayerRepository playerRepository
    ) {
        this.player = player;
        this.guiManager = guiManager;
        this.itemFactory = itemFactory;
        this.tokenManager = tokenManager;
        this.playerRepository = playerRepository;
        Inventory inv = Bukkit.createInventory(this, 54,
                Component.text("Sell Caught Fish", NamedTextColor.GOLD, TextDecoration.BOLD));
        bindInventory(inv);
        populate();
    }

    private void populate() {
        Inventory inv = getInventory();
        inv.clear();
        guiSlotToInvSlot.clear();
        GuiUtils.fillBorder(inv, Material.ORANGE_STAINED_GLASS_PANE);

        PlayerInventory pInv = player.getInventory();
        long totalValue = 0L;
        int totalCount = 0;

        int guiSlot = 10;
        for (int invSlot = 0; invSlot < pInv.getSize(); invSlot++) {
            ItemStack item = pInv.getItem(invSlot);
            if (!itemFactory.isAbyssalFish(item)) {
                continue;
            }
            long unitValue = itemFactory.getFishValue(item);
            totalValue += unitValue * item.getAmount();
            totalCount += item.getAmount();

            if (guiSlot < 44) {
                while (guiSlot % 9 == 0 || guiSlot % 9 == 8) {
                    guiSlot++;
                }
                if (guiSlot < 44) {
                    inv.setItem(guiSlot, item.clone());
                    guiSlotToInvSlot.put(guiSlot, invSlot);
                    guiSlot++;
                }
            }
        }

        boolean autoSell = playerRepository.getCached(player.getUniqueId())
                .map(PlayerProfile::autoSell).orElse(false);

        inv.setItem(45, GuiUtils.backButton());
        inv.setItem(49, GuiUtils.button(
                Material.EMERALD_BLOCK,
                Component.text("Sell All Fish (" + totalCount + ")", NamedTextColor.GREEN, TextDecoration.BOLD),
                List.of(
                        Component.text("Total Payout: ", NamedTextColor.GRAY)
                                .append(Component.text(TokenManager.format(totalValue), NamedTextColor.GOLD)),
                        Component.text("Click any fish above to sell individually.", NamedTextColor.DARK_GRAY)
                )
        ));
        inv.setItem(53, GuiUtils.button(
                autoSell ? Material.LIME_DYE : Material.GRAY_DYE,
                Component.text("Auto-Sell: " + (autoSell ? "ON" : "OFF"),
                        autoSell ? NamedTextColor.GREEN : NamedTextColor.RED, TextDecoration.BOLD),
                List.of(Component.text("Automatically sells fish as soon as you catch them.", NamedTextColor.GRAY))
        ));
    }

    @Override
    public void onClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        if (raw == 45) {
            guiManager.openMainMenu(player);
            return;
        }
        if (raw == 53) {
            playerRepository.getCached(player.getUniqueId()).ifPresent(profile -> {
                profile.setAutoSell(!profile.autoSell());
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            });
            populate();
            return;
        }
        if (raw == 49) {
            long earned = sellAllInInventory(player, itemFactory, tokenManager);
            if (earned > 0) {
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
                player.sendMessage(Component.text("Sold all fish for ", NamedTextColor.GREEN)
                        .append(Component.text(TokenManager.format(earned), NamedTextColor.GOLD, TextDecoration.BOLD)));
            } else {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1.0f);
            }
            populate();
            return;
        }

        Integer invSlot = guiSlotToInvSlot.get(raw);
        if (invSlot != null) {
            ItemStack item = player.getInventory().getItem(invSlot);
            if (itemFactory.isAbyssalFish(item)) {
                long payout = itemFactory.getFishValue(item) * item.getAmount();
                player.getInventory().setItem(invSlot, null);
                tokenManager.addTokens(player.getUniqueId(), payout);
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
                player.sendMessage(Component.text("Sold fish for ", NamedTextColor.GREEN)
                        .append(Component.text(TokenManager.format(payout), NamedTextColor.GOLD)));
                populate();
            }
        }
    }

    public static long sellAllInInventory(Player player, AbyssalItemFactory itemFactory, TokenManager tokenManager) {
        PlayerInventory pInv = player.getInventory();
        long total = 0L;
        for (int i = 0; i < pInv.getSize(); i++) {
            ItemStack item = pInv.getItem(i);
            if (itemFactory.isAbyssalFish(item)) {
                total += itemFactory.getFishValue(item) * item.getAmount();
                pInv.setItem(i, null);
            }
        }
        if (total > 0L) {
            tokenManager.addTokens(player.getUniqueId(), total);
        }
        return total;
    }
}

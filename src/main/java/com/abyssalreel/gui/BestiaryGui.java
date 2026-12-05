package com.abyssalreel.gui;

import com.abyssalreel.database.model.BestiaryEntry;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.registry.FishManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;

/**
 * Paginated 39-species Bestiary / Journal GUI showing caught counts, personal best weights, and locked entries.
 */
public final class BestiaryGui extends AbyssalGuiHolder {

    private static final int PAGE_SIZE = 28;
    private static final DecimalFormat WEIGHT_FMT = new DecimalFormat("0.00");

    private final Player player;
    private final GuiManager guiManager;
    private final FishManager fishManager;
    private final JournalRepository journalRepository;
    private final int page;

    public BestiaryGui(
            Player player,
            GuiManager guiManager,
            FishManager fishManager,
            JournalRepository journalRepository,
            int page
    ) {
        this.player = player;
        this.guiManager = guiManager;
        this.fishManager = fishManager;
        this.journalRepository = journalRepository;
        this.page = Math.max(0, page);
        Inventory inv = Bukkit.createInventory(this, 54,
                Component.text("AbyssalReel Bestiary", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));
        bindInventory(inv);
        populate();
    }

    private void populate() {
        Inventory inv = getInventory();
        inv.clear();
        GuiUtils.fillBorder(inv, Material.PURPLE_STAINED_GLASS_PANE);

        List<FishModel> allFish = List.copyOf(fishManager.getAllFish());
        Map<String, BestiaryEntry> entries = journalRepository.getCachedJournal(player.getUniqueId());

        int totalPages = Math.max(1, (int) Math.ceil(allFish.size() / (double) PAGE_SIZE));
        int currentPage = Math.min(page, totalPages - 1);
        int start = currentPage * PAGE_SIZE;

        inv.setItem(4, GuiUtils.button(
                Material.WRITABLE_BOOK,
                Component.text("Collection Progress", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD),
                List.of(Component.text("Discovered: " + entries.size() + " / " + allFish.size(), NamedTextColor.AQUA))
        ));

        int slot = 10;
        for (int i = start; i < Math.min(allFish.size(), start + PAGE_SIZE); i++) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            FishModel fish = allFish.get(i);
            BestiaryEntry entry = entries.get(fish.id());
            if (entry != null) {
                long price = fishManager.getEffectivePrice(fish);
                inv.setItem(slot, GuiUtils.button(
                        fish.iconMaterial(),
                        Component.text(fish.displayName(), fish.rarity().color(), TextDecoration.BOLD),
                        List.of(
                                Component.text("Rarity: ", NamedTextColor.GRAY)
                                        .append(Component.text(fish.rarity().displayName(), fish.rarity().color())),
                                Component.text("Caught: ", NamedTextColor.GRAY)
                                        .append(Component.text(entry.caughtCount() + "x", NamedTextColor.WHITE)),
                                Component.text("Best Weight: ", NamedTextColor.GRAY)
                                        .append(Component.text(WEIGHT_FMT.format(entry.bestWeight()) + " kg", NamedTextColor.AQUA)),
                                Component.text("Base Value: ", NamedTextColor.GRAY)
                                        .append(Component.text(TokenManager.format(price), NamedTextColor.GOLD)),
                                Component.empty(),
                                Component.text(fish.lore(), NamedTextColor.DARK_GRAY)
                        )
                ));
            } else {
                RarityTier effectiveMinRod = fishManager.getEffectiveMinRodTier(fish.rarity());
                inv.setItem(slot, GuiUtils.button(
                        Material.GRAY_DYE,
                        Component.text("??? (" + fish.rarity().displayName() + ")", NamedTextColor.DARK_GRAY, TextDecoration.BOLD),
                        List.of(
                                Component.text("Min Rod Tier: ", NamedTextColor.GRAY)
                                        .append(Component.text(effectiveMinRod.displayName(), effectiveMinRod.color())),
                                Component.text("Catch this species to unlock its entry.", NamedTextColor.DARK_GRAY)
                        )
                ));
            }
            slot++;
        }

        inv.setItem(45, GuiUtils.backButton());
        if (currentPage > 0) {
            inv.setItem(48, GuiUtils.button(Material.PAPER, Component.text("Previous Page", NamedTextColor.YELLOW), List.of()));
        }
        inv.setItem(49, GuiUtils.button(Material.COMPASS,
                Component.text("Page " + (currentPage + 1) + "/" + totalPages, NamedTextColor.AQUA), List.of()));
        if (currentPage < totalPages - 1) {
            inv.setItem(50, GuiUtils.button(Material.PAPER, Component.text("Next Page", NamedTextColor.YELLOW), List.of()));
        }
    }

    @Override
    public void onClick(InventoryClickEvent event) {
        boolean isPageArrow = event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.PAPER;
        switch (event.getRawSlot()) {
            case 45 -> guiManager.openMainMenu(player);
            case 48 -> {
                if (page > 0 && isPageArrow) {
                    guiManager.openBestiary(player, page - 1);
                }
            }
            case 50 -> {
                if (isPageArrow) {
                    guiManager.openBestiary(player, page + 1);
                }
            }
            default -> { }
        }
    }
}

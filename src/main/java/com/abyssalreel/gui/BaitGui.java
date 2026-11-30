package com.abyssalreel.gui;

import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.factory.PDCKeys;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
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
import java.util.Optional;

/**
 * Bait & Enchantment application GUI: click any bait or enchant book from your inventory to apply it to your target rod.
 */
public final class BaitGui extends AbyssalGuiHolder {

    private final Player player;
    private final GuiManager guiManager;
    private final PDCKeys keys;
    private final AbyssalItemFactory itemFactory;
    private final BaitManager baitManager;
    private final EnchantManager enchantManager;
    private final Map<Integer, Integer> guiSlotToInvSlot = new HashMap<>();
    private int targetRodSlot = -1;

    public BaitGui(
            Player player,
            GuiManager guiManager,
            PDCKeys keys,
            AbyssalItemFactory itemFactory,
            BaitManager baitManager,
            EnchantManager enchantManager
    ) {
        this.player = player;
        this.guiManager = guiManager;
        this.keys = keys;
        this.itemFactory = itemFactory;
        this.baitManager = baitManager;
        this.enchantManager = enchantManager;
        Inventory inv = Bukkit.createInventory(this, 54,
                Component.text("Attach Bait & Enchants", NamedTextColor.YELLOW, TextDecoration.BOLD));
        bindInventory(inv);
        populate();
    }

    private void populate() {
        Inventory inv = getInventory();
        inv.clear();
        guiSlotToInvSlot.clear();
        GuiUtils.fillBorder(inv, Material.YELLOW_STAINED_GLASS_PANE);

        targetRodSlot = findTargetRodSlot();
        if (targetRodSlot >= 0) {
            ItemStack rod = player.getInventory().getItem(targetRodSlot);
            inv.setItem(4, rod.clone());
        } else {
            inv.setItem(4, GuiUtils.button(
                    Material.BARRIER,
                    Component.text("No AbyssalReel Rod Found", NamedTextColor.RED, TextDecoration.BOLD),
                    List.of(Component.text("Keep an AbyssalReel Rod in your inventory or hand.", NamedTextColor.GRAY))
            ));
        }

        PlayerInventory pInv = player.getInventory();
        int guiSlot = 10;
        for (int i = 0; i < pInv.getSize(); i++) {
            ItemStack item = pInv.getItem(i);
            if (!itemFactory.isAbyssalBait(item) && !itemFactory.isEnchantBook(item)) {
                continue;
            }
            if (guiSlot < 44) {
                while (guiSlot % 9 == 0 || guiSlot % 9 == 8) {
                    guiSlot++;
                }
                if (guiSlot < 44) {
                    inv.setItem(guiSlot, item.clone());
                    guiSlotToInvSlot.put(guiSlot, i);
                    guiSlot++;
                }
            }
        }

        inv.setItem(45, GuiUtils.backButton());
        inv.setItem(49, GuiUtils.button(
                Material.OAK_SIGN,
                Component.text("How to Use", NamedTextColor.AQUA, TextDecoration.BOLD),
                List.of(
                        Component.text("Click any Bait or Enchant Book above", NamedTextColor.GRAY),
                        Component.text("to apply it directly to your shown Rod.", NamedTextColor.GRAY)
                )
        ));
    }

    private int findTargetRodSlot() {
        PlayerInventory pInv = player.getInventory();
        int held = pInv.getHeldItemSlot();
        if (itemFactory.isAbyssalRod(pInv.getItem(held))) {
            return held;
        }
        for (int i = 0; i < pInv.getSize(); i++) {
            if (itemFactory.isAbyssalRod(pInv.getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void onClick(InventoryClickEvent event) {
        if (event.getRawSlot() == 45) {
            guiManager.openMainMenu(player);
            return;
        }
        Integer sourceSlot = guiSlotToInvSlot.get(event.getRawSlot());
        if (sourceSlot == null || targetRodSlot < 0) {
            return;
        }
        ItemStack rod = player.getInventory().getItem(targetRodSlot);
        ItemStack source = player.getInventory().getItem(sourceSlot);
        if (!itemFactory.isAbyssalRod(rod) || source == null) {
            populate();
            return;
        }

        if (itemFactory.isAbyssalBait(source)) {
            Optional<BaitModel> baitOpt = itemFactory.getBait(source);
            if (baitOpt.isPresent()) {
                int amt = source.getAmount();
                if (baitManager.attachBait(rod, keys, baitOpt.get(), amt)) {
                    player.getInventory().setItem(sourceSlot, null);
                    itemFactory.refreshRodLore(rod);
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
                    player.sendMessage(Component.text("Attached " + amt + "x " + baitOpt.get().displayName() + " to your Rod!", NamedTextColor.GREEN));
                }
            }
        } else if (itemFactory.isEnchantBook(source)) {
            Optional<AbyssalItemFactory.EnchantBookData> dataOpt = itemFactory.getEnchantBookData(source);
            if (dataOpt.isPresent()) {
                AbyssalItemFactory.EnchantBookData data = dataOpt.get();
                if (!enchantManager.isEnchantsEnabled()) {
                    player.sendMessage(Component.text("Rod enchantments are currently disabled.", NamedTextColor.RED));
                    return;
                }
                if (enchantManager.applyEnchant(rod, keys, data.type(), data.level())) {
                    if (source.getAmount() > 1) {
                        source.setAmount(source.getAmount() - 1);
                    } else {
                        player.getInventory().setItem(sourceSlot, null);
                    }
                    itemFactory.refreshRodLore(rod);
                    player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.9f, 1.2f);
                    player.sendMessage(Component.text("Applied " + data.type().displayName() + " " + data.type().toRoman(data.level()) + "!", NamedTextColor.LIGHT_PURPLE));
                } else {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                    player.sendMessage(Component.text("Your rod already has an equal or higher level of that enchantment.", NamedTextColor.RED));
                }
            }
        }
        populate();
    }
}

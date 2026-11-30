package com.abyssalreel.items.factory;

import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodAbilityType;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import com.abyssalreel.items.registry.RodManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Factory and PDC reader for AbyssalReel Rods, Baits, Enchantment Books, and Caught Fish.
 */
public final class AbyssalItemFactory {

    public static final String KIND_ROD = "rod";
    public static final String KIND_BAIT = "bait";
    public static final String KIND_ENCHANT_BOOK = "enchant_book";
    public static final String KIND_FISH = "fish";

    private static final DecimalFormat WEIGHT_FMT = new DecimalFormat("0.00");
    private static final DecimalFormat STAT_FMT = new DecimalFormat("0.##");
    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final PDCKeys keys;
    private final RodManager rodManager;
    private final BaitManager baitManager;
    private final EnchantManager enchantManager;
    private final FishManager fishManager;

    public AbyssalItemFactory(
            PDCKeys keys,
            RodManager rodManager,
            BaitManager baitManager,
            EnchantManager enchantManager,
            FishManager fishManager
    ) {
        this.keys = keys;
        this.rodManager = rodManager;
        this.baitManager = baitManager;
        this.enchantManager = enchantManager;
        this.fishManager = fishManager;
    }

    public ItemStack createRod(RodModel rod) {
        return createRod(rod, null, 0, Collections.emptyMap());
    }

    public ItemStack createRod(
            RodModel rod,
            String baitId,
            int baitAmount,
            Map<RodEnchantType, Integer> enchants
    ) {
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keys.itemKind(), PersistentDataType.STRING, KIND_ROD);
        pdc.set(keys.rodId(), PersistentDataType.STRING, rod.id());

        if (baitId != null && baitAmount > 0 && baitManager.getBait(baitId).isPresent()) {
            pdc.set(keys.rodBaitId(), PersistentDataType.STRING, baitId);
            pdc.set(keys.rodBaitAmount(), PersistentDataType.INTEGER, Math.min(999, baitAmount));
        }

        if (rod.abilityType() == RodAbilityType.LIGHTWEIGHT) {
            meta.setUnbreakable(true);
        }
        if (rod.customModelData() > 0) {
            CustomModelDataComponent cmdComponent = meta.getCustomModelDataComponent();
            cmdComponent.setFloats(List.of((float) rod.customModelData()));
            meta.setCustomModelDataComponent(cmdComponent);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);

        if (enchants != null && !enchants.isEmpty()) {
            enchantManager.writeEnchants(item, keys, enchants);
        }
        refreshRodLore(item);
        return item;
    }

    public void refreshRodLore(ItemStack rodItem) {
        Optional<RodModel> rodOpt = getRod(rodItem);
        if (rodOpt.isEmpty()) {
            return;
        }
        RodModel rod = rodOpt.get();
        ItemMeta meta = rodItem.getItemMeta();

        meta.displayName(styledTierName(rod.tier(), rod.displayName()).decoration(TextDecoration.BOLD, true));

        List<Component> lore = new ArrayList<>();
        lore.add(line("Tier: ", NamedTextColor.GRAY)
                .append(Component.text(rod.tier().displayName(), rod.tier().color())));
        lore.add(line("Max Catch: ", NamedTextColor.GRAY)
                .append(Component.text(rod.maxCatchableRarity().displayName(), rod.maxCatchableRarity().color())));
        lore.add(Component.empty());
        lore.add(statLine("Luck", "+" + STAT_FMT.format(rod.luck()) + "%", NamedTextColor.GREEN));
        lore.add(statLine("Control", STAT_FMT.format(rod.controlMultiplier()) + "x", NamedTextColor.AQUA));
        lore.add(statLine("Lure Speed", "+" + STAT_FMT.format(rod.lureSpeed()) + "%", NamedTextColor.YELLOW));
        lore.add(statLine("Resilience", "+" + STAT_FMT.format(rod.resilience()) + "%", NamedTextColor.LIGHT_PURPLE));
        lore.add(Component.empty());
        lore.add(Component.text("Passive: ", NamedTextColor.GOLD)
                .append(Component.text(rod.abilityName(), NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text(rod.abilityDescription(), NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));

        Optional<BaitManager.AttachedBait> attached = baitManager.getAttachedBait(rodItem, keys);
        lore.add(Component.empty());
        if (attached.isPresent()) {
            BaitManager.AttachedBait ab = attached.get();
            lore.add(Component.text("Bait: ", NamedTextColor.YELLOW)
                    .append(Component.text(ab.bait().displayName() + " x" + ab.amount(), ab.bait().tier().color()))
                    .decoration(TextDecoration.ITALIC, false));
        } else {
            lore.add(Component.text("Bait: None (Use /fish bait)", NamedTextColor.DARK_GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        }

        Map<RodEnchantType, Integer> enchants = enchantManager.readEnchants(rodItem, keys);
        if (!enchants.isEmpty()) {
            lore.add(Component.empty());
            lore.add(Component.text("Enchantments:", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
            for (Map.Entry<RodEnchantType, Integer> e : enchants.entrySet()) {
                lore.add(Component.text(" • " + e.getKey().displayName() + " " + e.getKey().toRoman(e.getValue()),
                                NamedTextColor.LIGHT_PURPLE)
                        .decoration(TextDecoration.ITALIC, false));
            }
        }

        meta.lore(lore);
        rodItem.setItemMeta(meta);
    }

    public ItemStack createBait(BaitModel bait, int amount) {
        int clamped = Math.max(1, Math.min(64, amount));
        ItemStack item = new ItemStack(bait.iconMaterial(), clamped);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(keys.itemKind(), PersistentDataType.STRING, KIND_BAIT);
        meta.getPersistentDataContainer().set(keys.baitId(), PersistentDataType.STRING, bait.id());

        meta.displayName(styledTierName(bait.tier(), bait.displayName()).decoration(TextDecoration.BOLD, true));
        List<Component> lore = List.of(
                line("Bait Tier: ", NamedTextColor.GRAY)
                        .append(Component.text(bait.tier().displayName(), bait.tier().color())),
                Component.text(bait.description(), NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Attach via /fish bait or drag onto a Rod.", NamedTextColor.DARK_GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createEnchantBook(RodEnchantType enchant, int level) {
        int clamped = Math.max(1, Math.min(enchant.maxLevel(), level));
        ItemStack item = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keys.itemKind(), PersistentDataType.STRING, KIND_ENCHANT_BOOK);
        pdc.set(keys.enchantId(), PersistentDataType.STRING, enchant.name());
        pdc.set(keys.enchantLevel(), PersistentDataType.INTEGER, clamped);

        meta.displayName(Component.text(
                        "Rod Enchant: " + enchant.displayName() + " " + enchant.toRoman(clamped),
                        NamedTextColor.LIGHT_PURPLE)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));
        meta.lore(List.of(
                Component.text(enchant.description(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Apply to any AbyssalReel Rod in your inventory.", NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createFish(FishModel fish, double weightKg, long tokenValue, String anglerName) {
        ItemStack item = new ItemStack(fish.iconMaterial());
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keys.itemKind(), PersistentDataType.STRING, KIND_FISH);
        pdc.set(keys.fishId(), PersistentDataType.STRING, fish.id());
        pdc.set(keys.fishWeight(), PersistentDataType.DOUBLE, weightKg);
        pdc.set(keys.fishRarity(), PersistentDataType.STRING, fish.rarity().name());
        pdc.set(keys.fishValue(), PersistentDataType.LONG, tokenValue);
        if (anglerName != null) {
            pdc.set(keys.fishCaughtBy(), PersistentDataType.STRING, anglerName);
        }
        pdc.set(keys.fishCaughtAt(), PersistentDataType.LONG, System.currentTimeMillis());

        meta.displayName(styledTierName(fish.rarity(), fish.displayName()).decoration(TextDecoration.BOLD, true));
        List<Component> lore = new ArrayList<>();
        lore.add(line("Rarity: ", NamedTextColor.GRAY)
                .append(Component.text(fish.rarity().displayName(), fish.rarity().color())));
        lore.add(line("Weight: ", NamedTextColor.GRAY)
                .append(Component.text(WEIGHT_FMT.format(weightKg) + " kg", NamedTextColor.WHITE)));
        lore.add(line("Sell Value: ", NamedTextColor.GRAY)
                .append(Component.text(tokenValue + " \u26C3 Fish Tokens", NamedTextColor.GOLD)));
        if (anglerName != null && !anglerName.isBlank()) {
            lore.add(line("Caught By: ", NamedTextColor.GRAY)
                    .append(Component.text(anglerName, NamedTextColor.AQUA)));
        }
        lore.add(Component.empty());
        lore.add(Component.text(fish.lore(), NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    // --- PDC Inspection Helpers ---

    public Optional<String> getItemKind(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(keys.itemKind(), PersistentDataType.STRING));
    }

    public boolean isAbyssalRod(ItemStack item) {
        return KIND_ROD.equals(getItemKind(item).orElse(null));
    }

    public boolean isAbyssalBait(ItemStack item) {
        return KIND_BAIT.equals(getItemKind(item).orElse(null));
    }

    public boolean isEnchantBook(ItemStack item) {
        return KIND_ENCHANT_BOOK.equals(getItemKind(item).orElse(null));
    }

    public boolean isAbyssalFish(ItemStack item) {
        return KIND_FISH.equals(getItemKind(item).orElse(null));
    }

    public Optional<RodModel> getRod(ItemStack item) {
        if (!isAbyssalRod(item)) {
            return Optional.empty();
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(keys.rodId(), PersistentDataType.STRING);
        return rodManager.getRod(id);
    }

    public Optional<BaitModel> getBait(ItemStack item) {
        if (!isAbyssalBait(item)) {
            return Optional.empty();
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(keys.baitId(), PersistentDataType.STRING);
        return baitManager.getBait(id);
    }

    public Optional<EnchantBookData> getEnchantBookData(ItemStack item) {
        if (!isEnchantBook(item)) {
            return Optional.empty();
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        RodEnchantType type = RodEnchantType.fromString(pdc.get(keys.enchantId(), PersistentDataType.STRING));
        Integer level = pdc.get(keys.enchantLevel(), PersistentDataType.INTEGER);
        if (type == null || level == null) {
            return Optional.empty();
        }
        return Optional.of(new EnchantBookData(type, level));
    }

    public Optional<FishModel> getFish(ItemStack item) {
        if (!isAbyssalFish(item)) {
            return Optional.empty();
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(keys.fishId(), PersistentDataType.STRING);
        return fishManager.getFish(id);
    }

    public long getFishValue(ItemStack item) {
        if (!isAbyssalFish(item)) {
            return 0L;
        }
        Long val = item.getItemMeta().getPersistentDataContainer().get(keys.fishValue(), PersistentDataType.LONG);
        return val != null ? Math.max(0L, val) : 0L;
    }

    public double getFishWeight(ItemStack item) {
        if (!isAbyssalFish(item)) {
            return 0.0;
        }
        Double w = item.getItemMeta().getPersistentDataContainer().get(keys.fishWeight(), PersistentDataType.DOUBLE);
        return w != null ? Math.max(0.0, w) : 0.0;
    }

    public static String serializeItemBase64(ItemStack item) {
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    public static ItemStack deserializeItemBase64(String base64) {
        byte[] bytes = Base64.getDecoder().decode(base64);
        return ItemStack.deserializeBytes(bytes);
    }

    private Component styledTierName(RarityTier tier, String name) {
        if (tier.isRainbowObfuscated()) {
            return MINI.deserialize("<!italic><rainbow><obfuscated>*</obfuscated> " + name + " <obfuscated>*</obfuscated></rainbow>");
        }
        return Component.text(name, tier.color()).decoration(TextDecoration.ITALIC, false);
    }

    private Component line(String prefix, NamedTextColor color) {
        return Component.text(prefix, color).decoration(TextDecoration.ITALIC, false);
    }

    private Component statLine(String label, String value, NamedTextColor valueColor) {
        return Component.text(" • " + label + ": ", NamedTextColor.GRAY)
                .append(Component.text(value, valueColor))
                .decoration(TextDecoration.ITALIC, false);
    }

    public record EnchantBookData(RodEnchantType type, int level) {}
}

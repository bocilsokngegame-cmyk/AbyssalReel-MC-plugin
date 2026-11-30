package com.abyssalreel.items.factory;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Centralized PersistentDataContainer (PDC) keys for AbyssalReel items and cosmetic entities.
 */
public final class PDCKeys {

    private final NamespacedKey itemKind;
    private final NamespacedKey rodId;
    private final NamespacedKey rodBaitId;
    private final NamespacedKey rodBaitAmount;
    private final NamespacedKey rodEnchants;
    private final NamespacedKey baitId;
    private final NamespacedKey enchantId;
    private final NamespacedKey enchantLevel;
    private final NamespacedKey fishId;
    private final NamespacedKey fishWeight;
    private final NamespacedKey fishRarity;
    private final NamespacedKey fishValue;
    private final NamespacedKey fishCaughtBy;
    private final NamespacedKey fishCaughtAt;
    private final NamespacedKey cosmeticFirework;

    public PDCKeys(Plugin plugin) {
        this.itemKind = new NamespacedKey(plugin, "item_kind");
        this.rodId = new NamespacedKey(plugin, "rod_id");
        this.rodBaitId = new NamespacedKey(plugin, "rod_bait_id");
        this.rodBaitAmount = new NamespacedKey(plugin, "rod_bait_amount");
        this.rodEnchants = new NamespacedKey(plugin, "rod_enchants");
        this.baitId = new NamespacedKey(plugin, "bait_id");
        this.enchantId = new NamespacedKey(plugin, "enchant_id");
        this.enchantLevel = new NamespacedKey(plugin, "enchant_level");
        this.fishId = new NamespacedKey(plugin, "fish_id");
        this.fishWeight = new NamespacedKey(plugin, "fish_weight");
        this.fishRarity = new NamespacedKey(plugin, "fish_rarity");
        this.fishValue = new NamespacedKey(plugin, "fish_value");
        this.fishCaughtBy = new NamespacedKey(plugin, "fish_caught_by");
        this.fishCaughtAt = new NamespacedKey(plugin, "fish_caught_at");
        this.cosmeticFirework = new NamespacedKey(plugin, "cosmetic_firework");
    }

    public NamespacedKey itemKind() { return itemKind; }
    public NamespacedKey rodId() { return rodId; }
    public NamespacedKey rodBaitId() { return rodBaitId; }
    public NamespacedKey rodBaitAmount() { return rodBaitAmount; }
    public NamespacedKey rodEnchants() { return rodEnchants; }
    public NamespacedKey baitId() { return baitId; }
    public NamespacedKey enchantId() { return enchantId; }
    public NamespacedKey enchantLevel() { return enchantLevel; }
    public NamespacedKey fishId() { return fishId; }
    public NamespacedKey fishWeight() { return fishWeight; }
    public NamespacedKey fishRarity() { return fishRarity; }
    public NamespacedKey fishValue() { return fishValue; }
    public NamespacedKey fishCaughtBy() { return fishCaughtBy; }
    public NamespacedKey fishCaughtAt() { return fishCaughtAt; }
    public NamespacedKey cosmeticFirework() { return cosmeticFirework; }
}

package com.abyssalreel.shop;

import com.abyssalreel.database.model.ShopItemRecord;
import com.abyssalreel.database.model.ShopItemRecord.ShopItemType;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.RodManager;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/**
 * Domain view over a persistent ShopItemRecord, resolving deliverable ItemStacks cleanly.
 */
public final class ShopItem {

    private final ShopItemRecord record;

    public ShopItem(ShopItemRecord record) {
        this.record = record;
    }

    public ShopItemRecord record() {
        return record;
    }

    public String shopId() { return record.shopId(); }
    public ShopItemType itemType() { return record.itemType(); }
    public long price() { return record.price(); }
    public int globalStock() { return record.globalStock(); }
    public int maxGlobalStock() { return record.maxGlobalStock(); }
    public int playerLimit() { return record.playerLimit(); }
    public long restockIntervalSeconds() { return record.restockIntervalSeconds(); }
    public boolean enabled() { return record.enabled(); }

    public boolean isRestockDue(long nowMs) {
        if (record.restockIntervalSeconds() <= 0L || record.maxGlobalStock() < 0) {
            return false;
        }
        return (nowMs - record.lastRestockAt()) >= (record.restockIntervalSeconds() * 1000L);
    }

    public Optional<ItemStack> resolveItemStack(
            AbyssalItemFactory itemFactory,
            RodManager rodManager,
            BaitManager baitManager
    ) {
        return switch (record.itemType()) {
            case ROD -> rodManager.getRod(record.referenceId()).map(itemFactory::createRod);
            case BAIT -> baitManager.getBait(record.referenceId()).map(b -> itemFactory.createBait(b, 10));
            case ENCHANT -> {
                RodEnchantType type = RodEnchantType.fromString(record.referenceId());
                yield type != null ? Optional.of(itemFactory.createEnchantBook(type, 1)) : Optional.empty();
            }
            case CUSTOM -> {
                if (record.serializedItemBase64() == null || record.serializedItemBase64().isBlank()) {
                    yield Optional.empty();
                }
                try {
                    ItemStack decoded = AbyssalItemFactory.deserializeItemBase64(record.serializedItemBase64());
                    yield decoded.getType() != Material.AIR ? Optional.of(decoded) : Optional.empty();
                } catch (Exception ex) {
                    yield Optional.empty();
                }
            }
        };
    }
}

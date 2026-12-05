package com.abyssalreel.shop;

import com.abyssalreel.database.model.ShopItemRecord;
import com.abyssalreel.database.model.ShopItemRecord.ShopItemType;
import com.abyssalreel.database.repository.ShopRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.RodManager;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Manages Fish Token Shop listings, timed restocks, stock/player limits, and admin CRUD.
 */
public final class ShopManager {

    private final ShopRepository shopRepository;
    private final TokenManager tokenManager;
    private final AbyssalItemFactory itemFactory;
    private final RodManager rodManager;
    private final BaitManager baitManager;
    private final EnchantManager enchantManager;

    public ShopManager(
            ShopRepository shopRepository,
            TokenManager tokenManager,
            AbyssalItemFactory itemFactory,
            RodManager rodManager,
            BaitManager baitManager,
            EnchantManager enchantManager
    ) {
        this.shopRepository = shopRepository;
        this.tokenManager = tokenManager;
        this.itemFactory = itemFactory;
        this.rodManager = rodManager;
        this.baitManager = baitManager;
        this.enchantManager = enchantManager;
        seedDefaultsIfEmpty();
    }

    private void seedDefaultsIfEmpty() {
        if (!shopRepository.getAllItems().isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();

        for (RodModel rod : rodManager.getAllRods()) {
            int limit = rod.tokenPrice() == 0L ? 1 : -1;
            shopRepository.upsertItemAsync(new ShopItemRecord(
                    "rod_" + rod.id(),
                    ShopItemType.ROD,
                    rod.id(),
                    null,
                    rod.tokenPrice(),
                    -1,
                    -1,
                    limit,
                    0L,
                    now,
                    true
            ));
        }
        for (BaitModel bait : baitManager.getAllBaits()) {
            shopRepository.upsertItemAsync(new ShopItemRecord(
                    "bait_" + bait.id(),
                    ShopItemType.BAIT,
                    bait.id(),
                    null,
                    bait.pricePerTen(),
                    -1,
                    -1,
                    -1,
                    0L,
                    now,
                    true
            ));
        }

        long[] enchantPrices = {2_500L, 3_500L, 5_000L, 4_500L, 6_000L};
        RodEnchantType[] enchants = RodEnchantType.values();
        for (int i = 0; i < enchants.length; i++) {
            RodEnchantType type = enchants[i];
            long price = i < enchantPrices.length ? enchantPrices[i] : 5_000L;
            shopRepository.upsertItemAsync(new ShopItemRecord(
                    "enchant_" + type.name().toLowerCase(Locale.ROOT),
                    ShopItemType.ENCHANT,
                    type.name(),
                    null,
                    price,
                    -1,
                    -1,
                    -1,
                    0L,
                    now,
                    true
            ));
        }
    }

    public List<ShopItem> getVisibleItems(ShopItemType filterType) {
        long now = System.currentTimeMillis();
        List<ShopItem> list = new ArrayList<>();
        for (ShopItemRecord rec : shopRepository.getAllItems()) {
            if (!rec.enabled()) {
                continue;
            }
            if (rec.itemType() == ShopItemType.ENCHANT && !enchantManager.isEnchantsEnabled()) {
                continue;
            }
            if (filterType != null && rec.itemType() != filterType) {
                continue;
            }
            ShopItem item = new ShopItem(rec);
            if (item.isRestockDue(now)) {
                ShopItemRecord restocked = new ShopItemRecord(
                        rec.shopId(), rec.itemType(), rec.referenceId(), rec.serializedItemBase64(),
                        rec.price(), rec.maxGlobalStock(), rec.maxGlobalStock(), rec.playerLimit(),
                        rec.restockIntervalSeconds(), now, rec.enabled()
                );
                shopRepository.upsertItemAsync(restocked);
                item = new ShopItem(restocked);
            }
            list.add(item);
        }
        list.sort(Comparator.comparingLong(ShopItem::price).thenComparing(ShopItem::shopId));
        return list;
    }

    public Optional<ShopItem> getItem(String shopId) {
        return shopRepository.getItem(shopId.toLowerCase(Locale.ROOT)).map(ShopItem::new);
    }

    public int getRemainingPlayerLimit(Player player, ShopItem item) {
        if (item.playerLimit() < 0) {
            return -1;
        }
        int bought = shopRepository.getPurchasedCount(player.getUniqueId(), item.shopId());
        return Math.max(0, item.playerLimit() - bought);
    }

    public synchronized PurchaseResult purchaseItem(Player player, String shopId) {
        Optional<ShopItemRecord> recOpt = shopRepository.getItem(shopId);
        if (recOpt.isEmpty()) {
            return new PurchaseResult(false, "Shop item not found.");
        }
        ShopItemRecord rec = recOpt.get();
        if (!rec.enabled()) {
            return new PurchaseResult(false, "This item is currently disabled.");
        }
        if (rec.itemType() == ShopItemType.ENCHANT && !enchantManager.isEnchantsEnabled()) {
            return new PurchaseResult(false, "Rod enchantments are currently disabled by an admin.");
        }

        long now = System.currentTimeMillis();
        ShopItem wrapper = new ShopItem(rec);
        if (wrapper.isRestockDue(now)) {
            rec = new ShopItemRecord(
                    rec.shopId(), rec.itemType(), rec.referenceId(), rec.serializedItemBase64(),
                    rec.price(), rec.maxGlobalStock(), rec.maxGlobalStock(), rec.playerLimit(),
                    rec.restockIntervalSeconds(), now, rec.enabled()
            );
            shopRepository.upsertItemAsync(rec);
            wrapper = new ShopItem(rec);
        }

        if (rec.globalStock() == 0) {
            return new PurchaseResult(false, "Out of global stock!");
        }

        int boughtCount = shopRepository.getPurchasedCount(player.getUniqueId(), rec.shopId());
        if (rec.playerLimit() >= 0 && boughtCount >= rec.playerLimit()) {
            return new PurchaseResult(false, "You reached the personal purchase limit (" + rec.playerLimit() + ") for this item.");
        }

        if (!tokenManager.hasTokens(player.getUniqueId(), rec.price())) {
            return new PurchaseResult(false, "Insufficient Fish Tokens! Need " + TokenManager.format(rec.price()) + ".");
        }

        Optional<ItemStack> deliverableOpt = wrapper.resolveItemStack(itemFactory, rodManager, baitManager);
        if (deliverableOpt.isEmpty()) {
            return new PurchaseResult(false, "Item definition is invalid; contact an admin.");
        }

        if (!tokenManager.withdrawTokens(player.getUniqueId(), rec.price())) {
            return new PurchaseResult(false, "Payment failed; try again.");
        }

        if (rec.globalStock() > 0) {
            ShopItemRecord decremented = new ShopItemRecord(
                    rec.shopId(), rec.itemType(), rec.referenceId(), rec.serializedItemBase64(),
                    rec.price(), rec.globalStock() - 1, rec.maxGlobalStock(), rec.playerLimit(),
                    rec.restockIntervalSeconds(), rec.lastRestockAt(), rec.enabled()
            );
            shopRepository.upsertItemAsync(decremented);
        }

        if (rec.playerLimit() >= 0) {
            shopRepository.recordPurchaseAsync(player.getUniqueId(), rec.shopId(), boughtCount + 1);
        }

        Map<Integer, ItemStack> overflow = player.getInventory().addItem(deliverableOpt.get().clone());
        for (ItemStack drop : overflow.values()) {
            Item dropped = player.getWorld().dropItemNaturally(player.getLocation(), drop);
            dropped.setOwner(player.getUniqueId());
        }

        return new PurchaseResult(true, "Purchased for " + TokenManager.format(rec.price()) + "!");
    }

    // --- Admin Live CRUD ---

    public CompletableFuture<Void> addHeldItemAsync(
            String rawId,
            ItemStack heldItem,
            long price,
            int globalStock,
            int playerLimit
    ) {
        String shopId = rawId.trim().toLowerCase(Locale.ROOT);
        ShopItemType type = ShopItemType.CUSTOM;
        String refId = null;
        String base64 = AbyssalItemFactory.serializeItemBase64(heldItem);

        if (itemFactory.isAbyssalRod(heldItem) && heldItem.getAmount() == 1) {
            var rod = itemFactory.getRod(heldItem);
            if (rod.isPresent()) {
                type = ShopItemType.ROD;
                refId = rod.get().id();
                base64 = null;
            }
        }

        ShopItemRecord rec = new ShopItemRecord(
                shopId,
                type,
                refId,
                base64,
                Math.max(0L, price),
                globalStock,
                globalStock,
                playerLimit,
                0L,
                System.currentTimeMillis(),
                true
        );
        return shopRepository.upsertItemAsync(rec);
    }

    public boolean editItemField(String rawId, String field, long value) {
        String shopId = rawId.trim().toLowerCase(Locale.ROOT);
        Optional<ShopItemRecord> opt = shopRepository.getItem(shopId);
        if (opt.isEmpty()) {
            return false;
        }
        ShopItemRecord old = opt.get();
        ShopItemRecord updated = switch (field.toLowerCase(Locale.ROOT)) {
            case "price" -> new ShopItemRecord(old.shopId(), old.itemType(), old.referenceId(), old.serializedItemBase64(),
                    Math.max(0L, value), old.globalStock(), old.maxGlobalStock(), old.playerLimit(),
                    old.restockIntervalSeconds(), old.lastRestockAt(), old.enabled());
            case "stock" -> new ShopItemRecord(old.shopId(), old.itemType(), old.referenceId(), old.serializedItemBase64(),
                    old.price(), (int) value, (int) value, old.playerLimit(),
                    old.restockIntervalSeconds(), System.currentTimeMillis(), old.enabled());
            case "limit" -> new ShopItemRecord(old.shopId(), old.itemType(), old.referenceId(), old.serializedItemBase64(),
                    old.price(), old.globalStock(), old.maxGlobalStock(), (int) value,
                    old.restockIntervalSeconds(), old.lastRestockAt(), old.enabled());
            case "restock" -> new ShopItemRecord(old.shopId(), old.itemType(), old.referenceId(), old.serializedItemBase64(),
                    old.price(), old.globalStock(), old.maxGlobalStock(), old.playerLimit(),
                    Math.max(0L, value), System.currentTimeMillis(), old.enabled());
            default -> null;
        };
        if (updated == null) {
            return false;
        }
        shopRepository.upsertItemAsync(updated);
        return true;
    }

    public CompletableFuture<Boolean> removeItemAsync(String rawId) {
        return shopRepository.deleteItemAsync(rawId.trim().toLowerCase(Locale.ROOT));
    }

    public Optional<ItemStack> resolveDisplayItem(ShopItem item) {
        return item.resolveItemStack(itemFactory, rodManager, baitManager);
    }

    public boolean isValidHeldItem(ItemStack stack) {
        return stack != null && stack.getType() != Material.AIR;
    }

    public record PurchaseResult(boolean success, String message) {}
}

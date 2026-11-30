package com.abyssalreel.database.repository;

import com.abyssalreel.database.DatabaseManager;
import com.abyssalreel.database.SqlDialect;
import com.abyssalreel.database.model.ShopItemRecord;
import com.abyssalreel.database.model.ShopItemRecord.ShopItemType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persistent repository for Fish Token Shop listings, global stock, and per-player purchase limits.
 */
public final class ShopRepository {

    private final DatabaseManager db;
    private final Map<String, ShopItemRecord> items = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Integer>> playerPurchases = new ConcurrentHashMap<>();

    public ShopRepository(DatabaseManager db) {
        this.db = db;
    }

    public void loadAllBlocking() {
        db.runBlocking(conn -> {
            String sql = """
                    SELECT shop_id, item_type, reference_id, serialized_item, price, global_stock,
                           max_global_stock, player_limit, restock_interval_sec, last_restock_at, enabled
                    FROM ar_shop_items
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                items.clear();
                while (rs.next()) {
                    ShopItemRecord record = new ShopItemRecord(
                            rs.getString("shop_id"),
                            ShopItemType.fromString(rs.getString("item_type")),
                            rs.getString("reference_id"),
                            rs.getString("serialized_item"),
                            rs.getLong("price"),
                            rs.getInt("global_stock"),
                            rs.getInt("max_global_stock"),
                            rs.getInt("player_limit"),
                            rs.getLong("restock_interval_sec"),
                            rs.getLong("last_restock_at"),
                            rs.getBoolean("enabled")
                    );
                    items.put(record.shopId(), record);
                }
            }
        });
    }

    public Collection<ShopItemRecord> getAllItems() {
        return Collections.unmodifiableCollection(items.values());
    }

    public Optional<ShopItemRecord> getItem(String shopId) {
        return Optional.ofNullable(items.get(shopId));
    }

    public CompletableFuture<Void> upsertItemAsync(ShopItemRecord record) {
        items.put(record.shopId(), record);
        return db.runAsync(conn -> saveItem(conn, record));
    }

    public CompletableFuture<Boolean> deleteItemAsync(String shopId) {
        ShopItemRecord removed = items.remove(shopId);
        if (removed == null) {
            return CompletableFuture.completedFuture(false);
        }
        return db.supplyAsync(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM ar_shop_items WHERE shop_id = ?")) {
                ps.setString(1, shopId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM ar_shop_purchases WHERE shop_id = ?")) {
                ps.setString(1, shopId);
                ps.executeUpdate();
            }
            for (Map<String, Integer> map : playerPurchases.values()) {
                map.remove(shopId);
            }
            return true;
        });
    }

    public CompletableFuture<Map<String, Integer>> loadPlayerPurchasesAsync(UUID uuid) {
        Map<String, Integer> cached = playerPurchases.get(uuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }
        return db.supplyAsync(conn -> {
            Map<String, Integer> map = new ConcurrentHashMap<>();
            String sql = "SELECT shop_id, purchased_count FROM ar_shop_purchases WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        map.put(rs.getString("shop_id"), rs.getInt("purchased_count"));
                    }
                }
            }
            playerPurchases.put(uuid, map);
            return map;
        });
    }

    public int getPurchasedCount(UUID uuid, String shopId) {
        Map<String, Integer> map = playerPurchases.get(uuid);
        return map == null ? 0 : map.getOrDefault(shopId, 0);
    }

    public CompletableFuture<Void> recordPurchaseAsync(UUID uuid, String shopId, int newCount) {
        playerPurchases.computeIfAbsent(uuid, ignored -> new ConcurrentHashMap<>()).put(shopId, newCount);
        long now = System.currentTimeMillis();
        return db.runAsync(conn -> {
            String sql = SqlDialect.upsertShopPurchase(db.databaseType());
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, shopId);
                ps.setInt(3, newCount);
                ps.setLong(4, now);
                ps.executeUpdate();
            }
        });
    }

    public void evictPlayerPurchases(UUID uuid) {
        playerPurchases.remove(uuid);
    }

    private void saveItem(Connection conn, ShopItemRecord record) throws SQLException {
        String sql = SqlDialect.upsertShopItem(db.databaseType());
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, record.shopId());
            ps.setString(2, record.itemType().name());
            if (record.referenceId() == null) {
                ps.setNull(3, java.sql.Types.VARCHAR);
            } else {
                ps.setString(3, record.referenceId());
            }
            if (record.serializedItemBase64() == null) {
                ps.setNull(4, java.sql.Types.VARCHAR);
            } else {
                ps.setString(4, record.serializedItemBase64());
            }
            ps.setLong(5, record.price());
            ps.setInt(6, record.globalStock());
            ps.setInt(7, record.maxGlobalStock());
            ps.setInt(8, record.playerLimit());
            ps.setLong(9, record.restockIntervalSeconds());
            ps.setLong(10, record.lastRestockAt());
            ps.setBoolean(11, record.enabled());
            ps.executeUpdate();
        }
    }
}

package com.abyssalreel.database;

/**
 * Provides clean SQL syntax differences between SQLite and MySQL.
 */
public final class SqlDialect {

    private SqlDialect() {}

    public static String upsertPlayer(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_players
                    (uuid, username, tokens, control_mode, auto_sell, total_caught, total_earned, equipped_bait_id, equipped_bait_amount, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                    username = VALUES(username),
                    tokens = VALUES(tokens),
                    control_mode = VALUES(control_mode),
                    auto_sell = VALUES(auto_sell),
                    total_caught = VALUES(total_caught),
                    total_earned = VALUES(total_earned),
                    equipped_bait_id = VALUES(equipped_bait_id),
                    equipped_bait_amount = VALUES(equipped_bait_amount),
                    updated_at = VALUES(updated_at)
                    """;
        }
        return """
                INSERT INTO ar_players
                (uuid, username, tokens, control_mode, auto_sell, total_caught, total_earned, equipped_bait_id, equipped_bait_amount, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid) DO UPDATE SET
                username = excluded.username,
                tokens = excluded.tokens,
                control_mode = excluded.control_mode,
                auto_sell = excluded.auto_sell,
                total_caught = excluded.total_caught,
                total_earned = excluded.total_earned,
                equipped_bait_id = excluded.equipped_bait_id,
                equipped_bait_amount = excluded.equipped_bait_amount,
                updated_at = excluded.updated_at
                """;
    }

    public static String upsertBestiary(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_bestiary
                    (uuid, fish_id, caught_count, best_weight, first_caught_at, last_caught_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                    caught_count = VALUES(caught_count),
                    best_weight = VALUES(best_weight),
                    last_caught_at = VALUES(last_caught_at)
                    """;
        }
        return """
                INSERT INTO ar_bestiary
                (uuid, fish_id, caught_count, best_weight, first_caught_at, last_caught_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid, fish_id) DO UPDATE SET
                caught_count = excluded.caught_count,
                best_weight = excluded.best_weight,
                last_caught_at = excluded.last_caught_at
                """;
    }

    public static String upsertShopItem(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_shop_items
                    (shop_id, item_type, reference_id, serialized_item, price, global_stock, max_global_stock, player_limit, restock_interval_sec, last_restock_at, enabled)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                    item_type = VALUES(item_type),
                    reference_id = VALUES(reference_id),
                    serialized_item = VALUES(serialized_item),
                    price = VALUES(price),
                    global_stock = VALUES(global_stock),
                    max_global_stock = VALUES(max_global_stock),
                    player_limit = VALUES(player_limit),
                    restock_interval_sec = VALUES(restock_interval_sec),
                    last_restock_at = VALUES(last_restock_at),
                    enabled = VALUES(enabled)
                    """;
        }
        return """
                INSERT INTO ar_shop_items
                (shop_id, item_type, reference_id, serialized_item, price, global_stock, max_global_stock, player_limit, restock_interval_sec, last_restock_at, enabled)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(shop_id) DO UPDATE SET
                item_type = excluded.item_type,
                reference_id = excluded.reference_id,
                serialized_item = excluded.serialized_item,
                price = excluded.price,
                global_stock = excluded.global_stock,
                max_global_stock = excluded.max_global_stock,
                player_limit = excluded.player_limit,
                restock_interval_sec = excluded.restock_interval_sec,
                last_restock_at = excluded.last_restock_at,
                enabled = excluded.enabled
                """;
    }

    public static String upsertShopPurchase(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_shop_purchases (uuid, shop_id, purchased_count, last_purchased_at)
                    VALUES (?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                    purchased_count = VALUES(purchased_count),
                    last_purchased_at = VALUES(last_purchased_at)
                    """;
        }
        return """
                INSERT INTO ar_shop_purchases (uuid, shop_id, purchased_count, last_purchased_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(uuid, shop_id) DO UPDATE SET
                purchased_count = excluded.purchased_count,
                last_purchased_at = excluded.last_purchased_at
                """;
    }

    public static String upsertRarityOverride(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_rarity_overrides (rarity_id, weight, min_rod_tier)
                    VALUES (?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                    weight = VALUES(weight),
                    min_rod_tier = VALUES(min_rod_tier)
                    """;
        }
        return """
                INSERT INTO ar_rarity_overrides (rarity_id, weight, min_rod_tier)
                VALUES (?, ?, ?)
                ON CONFLICT(rarity_id) DO UPDATE SET
                weight = excluded.weight,
                min_rod_tier = excluded.min_rod_tier
                """;
    }

    public static String upsertFishOverride(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_fish_overrides (fish_id, base_price, progress_debuff, agility)
                    VALUES (?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                    base_price = VALUES(base_price),
                    progress_debuff = VALUES(progress_debuff),
                    agility = VALUES(agility)
                    """;
        }
        return """
                INSERT INTO ar_fish_overrides (fish_id, base_price, progress_debuff, agility)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(fish_id) DO UPDATE SET
                base_price = excluded.base_price,
                progress_debuff = excluded.progress_debuff,
                agility = excluded.agility
                """;
    }

    public static String upsertServerSetting(DatabaseType type) {
        if (type == DatabaseType.MYSQL) {
            return """
                    INSERT INTO ar_server_settings (setting_key, setting_value)
                    VALUES (?, ?)
                    ON DUPLICATE KEY UPDATE
                    setting_value = VALUES(setting_value)
                    """;
        }
        return """
                INSERT INTO ar_server_settings (setting_key, setting_value)
                VALUES (?, ?)
                ON CONFLICT(setting_key) DO UPDATE SET
                setting_value = excluded.setting_value
                """;
    }
}

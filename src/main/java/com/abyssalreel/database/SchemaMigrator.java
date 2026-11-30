package com.abyssalreel.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;

/**
 * Idempotent SQL schema creator for SQLite and MySQL backends.
 */
public final class SchemaMigrator {

    private final DatabaseType type;
    private final Logger logger;

    public SchemaMigrator(DatabaseType type, Logger logger) {
        this.type = type;
        this.logger = logger;
    }

    public void migrate(DatabaseManager db) throws SQLException {
        String longText = type == DatabaseType.MYSQL ? "MEDIUMTEXT" : "TEXT";

        List<String> statements = List.of(
                """
                CREATE TABLE IF NOT EXISTS ar_players (
                    uuid VARCHAR(36) PRIMARY KEY,
                    username VARCHAR(32) NOT NULL,
                    tokens BIGINT NOT NULL DEFAULT 0,
                    control_mode VARCHAR(24) NOT NULL DEFAULT 'TAP_HOLD',
                    auto_sell BOOLEAN NOT NULL DEFAULT FALSE,
                    total_caught BIGINT NOT NULL DEFAULT 0,
                    total_earned BIGINT NOT NULL DEFAULT 0,
                    equipped_bait_id VARCHAR(64) NULL,
                    equipped_bait_amount INT NOT NULL DEFAULT 0,
                    updated_at BIGINT NOT NULL
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS ar_bestiary (
                    uuid VARCHAR(36) NOT NULL,
                    fish_id VARCHAR(64) NOT NULL,
                    caught_count INT NOT NULL DEFAULT 0,
                    best_weight DOUBLE NOT NULL DEFAULT 0,
                    first_caught_at BIGINT NOT NULL,
                    last_caught_at BIGINT NOT NULL,
                    PRIMARY KEY (uuid, fish_id)
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS ar_shop_items (
                    shop_id VARCHAR(64) PRIMARY KEY,
                    item_type VARCHAR(24) NOT NULL,
                    reference_id VARCHAR(128) NULL,
                    serialized_item %s NULL,
                    price BIGINT NOT NULL,
                    global_stock INT NOT NULL DEFAULT -1,
                    max_global_stock INT NOT NULL DEFAULT -1,
                    player_limit INT NOT NULL DEFAULT -1,
                    restock_interval_sec BIGINT NOT NULL DEFAULT 0,
                    last_restock_at BIGINT NOT NULL DEFAULT 0,
                    enabled BOOLEAN NOT NULL DEFAULT TRUE
                )
                """.formatted(longText),
                """
                CREATE TABLE IF NOT EXISTS ar_shop_purchases (
                    uuid VARCHAR(36) NOT NULL,
                    shop_id VARCHAR(64) NOT NULL,
                    purchased_count INT NOT NULL DEFAULT 0,
                    last_purchased_at BIGINT NOT NULL,
                    PRIMARY KEY (uuid, shop_id)
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS ar_rarity_overrides (
                    rarity_id VARCHAR(32) PRIMARY KEY,
                    weight DOUBLE NOT NULL,
                    min_rod_tier VARCHAR(32) NOT NULL
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS ar_fish_overrides (
                    fish_id VARCHAR(64) PRIMARY KEY,
                    base_price BIGINT NOT NULL,
                    progress_debuff DOUBLE NOT NULL,
                    agility DOUBLE NOT NULL
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS ar_server_settings (
                    setting_key VARCHAR(64) PRIMARY KEY,
                    setting_value %s NOT NULL
                )
                """.formatted(longText)
        );

        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        }
        logger.info("Database schema verified successfully.");
    }
}

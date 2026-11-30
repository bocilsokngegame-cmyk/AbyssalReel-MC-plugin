package com.abyssalreel.core;

import com.abyssalreel.database.DatabaseType;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Immutable technical bootstrap settings loaded from config.yml.
 * Gameplay configuration (shop, rarities, fish stats) lives in the database.
 */
public record PluginSettings(
        DatabaseType databaseType,
        String sqliteFile,
        String mysqlHost,
        int mysqlPort,
        String mysqlDatabase,
        String mysqlUsername,
        String mysqlPassword,
        boolean mysqlUseSsl,
        int mysqlPoolSize,
        int flushIntervalSeconds,
        String bedrockPrefixFallback,
        int maxSameSpotCatches,
        double sameSpotRadius,
        long castCooldownMs,
        boolean debug
) {
    public static PluginSettings fromConfig(FileConfiguration config) {
        DatabaseType type = DatabaseType.fromString(config.getString("database.type", "SQLITE"));
        return new PluginSettings(
                type,
                config.getString("database.sqlite-file", "abyssalreel.db"),
                config.getString("database.mysql.host", "127.0.0.1"),
                config.getInt("database.mysql.port", 3306),
                config.getString("database.mysql.database", "abyssalreel"),
                config.getString("database.mysql.username", "root"),
                config.getString("database.mysql.password", ""),
                config.getBoolean("database.mysql.use-ssl", false),
                Math.max(2, config.getInt("database.mysql.pool-size", 10)),
                Math.max(5, config.getInt("database.flush-interval-seconds", 30)),
                config.getString("compatibility.bedrock-prefix-fallback", "."),
                Math.max(3, config.getInt("anti-exploit.max-same-spot-catches", 12)),
                Math.max(0.5, config.getDouble("anti-exploit.same-spot-radius", 1.5)),
                Math.max(100L, config.getLong("anti-exploit.cast-cooldown-ms", 400L)),
                config.getBoolean("debug", false)
        );
    }
}

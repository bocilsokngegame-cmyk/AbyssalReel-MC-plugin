package com.abyssalreel.database.repository;

import com.abyssalreel.database.DatabaseManager;
import com.abyssalreel.database.SqlDialect;
import com.abyssalreel.database.model.FishOverrideRecord;
import com.abyssalreel.database.model.RarityOverrideRecord;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Live-editable overrides for fish rarities, individual fish values, and server toggles.
 * Eliminates the need for admins to edit JSON/YAML files manually.
 */
public final class OverrideRepository {

    private final DatabaseManager db;
    private final Map<String, RarityOverrideRecord> rarityOverrides = new ConcurrentHashMap<>();
    private final Map<String, FishOverrideRecord> fishOverrides = new ConcurrentHashMap<>();
    private final Map<String, String> serverSettings = new ConcurrentHashMap<>();

    public OverrideRepository(DatabaseManager db) {
        this.db = db;
    }

    public void loadAllBlocking() {
        db.runBlocking(conn -> {
            rarityOverrides.clear();
            try (PreparedStatement ps = conn.prepareStatement("SELECT rarity_id, weight, min_rod_tier FROM ar_rarity_overrides");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RarityOverrideRecord rec = new RarityOverrideRecord(
                            rs.getString("rarity_id"),
                            rs.getDouble("weight"),
                            rs.getString("min_rod_tier")
                    );
                    rarityOverrides.put(rec.rarityId(), rec);
                }
            }

            fishOverrides.clear();
            try (PreparedStatement ps = conn.prepareStatement("SELECT fish_id, base_price, progress_debuff, agility FROM ar_fish_overrides");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FishOverrideRecord rec = new FishOverrideRecord(
                            rs.getString("fish_id"),
                            rs.getLong("base_price"),
                            rs.getDouble("progress_debuff"),
                            rs.getDouble("agility")
                    );
                    fishOverrides.put(rec.fishId(), rec);
                }
            }

            serverSettings.clear();
            try (PreparedStatement ps = conn.prepareStatement("SELECT setting_key, setting_value FROM ar_server_settings");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    serverSettings.put(rs.getString("setting_key"), rs.getString("setting_value"));
                }
            }
        });
    }

    public Optional<RarityOverrideRecord> getRarityOverride(String rarityId) {
        return Optional.ofNullable(rarityOverrides.get(rarityId));
    }

    public Map<String, RarityOverrideRecord> getAllRarityOverrides() {
        return Collections.unmodifiableMap(rarityOverrides);
    }

    public CompletableFuture<Void> saveRarityOverrideAsync(RarityOverrideRecord record) {
        rarityOverrides.put(record.rarityId(), record);
        return db.runAsync(conn -> {
            String sql = SqlDialect.upsertRarityOverride(db.databaseType());
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, record.rarityId());
                ps.setDouble(2, record.weight());
                ps.setString(3, record.minRodTier());
                ps.executeUpdate();
            }
        });
    }

    public Optional<FishOverrideRecord> getFishOverride(String fishId) {
        return Optional.ofNullable(fishOverrides.get(fishId));
    }

    public Map<String, FishOverrideRecord> getAllFishOverrides() {
        return Collections.unmodifiableMap(fishOverrides);
    }

    public CompletableFuture<Void> saveFishOverrideAsync(FishOverrideRecord record) {
        fishOverrides.put(record.fishId(), record);
        return db.runAsync(conn -> {
            String sql = SqlDialect.upsertFishOverride(db.databaseType());
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, record.fishId());
                ps.setLong(2, record.basePrice());
                ps.setDouble(3, record.progressDebuff());
                ps.setDouble(4, record.agility());
                ps.executeUpdate();
            }
        });
    }

    public String getSetting(String key, String defaultValue) {
        return serverSettings.getOrDefault(key, defaultValue);
    }

    public boolean getBooleanSetting(String key, boolean defaultValue) {
        String val = serverSettings.get(key);
        return val == null ? defaultValue : Boolean.parseBoolean(val);
    }

    public CompletableFuture<Void> setSettingAsync(String key, String value) {
        serverSettings.put(key, value);
        return db.runAsync(conn -> {
            String sql = SqlDialect.upsertServerSetting(db.databaseType());
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, key);
                ps.setString(2, value);
                ps.executeUpdate();
            }
        });
    }
}

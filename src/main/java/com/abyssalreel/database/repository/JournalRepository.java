package com.abyssalreel.database.repository;

import com.abyssalreel.database.DatabaseManager;
import com.abyssalreel.database.SqlDialect;
import com.abyssalreel.database.model.BestiaryEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Buffered async repository for player Bestiary/Journal catch records.
 */
public final class JournalRepository {

    private final DatabaseManager db;
    private final Map<UUID, Map<String, BestiaryEntry>> cache = new ConcurrentHashMap<>();

    public JournalRepository(DatabaseManager db) {
        this.db = db;
    }

    public CompletableFuture<Map<String, BestiaryEntry>> loadPlayerJournalAsync(UUID uuid) {
        Map<String, BestiaryEntry> existing = cache.get(uuid);
        if (existing != null) {
            return CompletableFuture.completedFuture(existing);
        }
        return db.supplyAsync(conn -> {
            Map<String, BestiaryEntry> entries = new ConcurrentHashMap<>();
            String sql = "SELECT fish_id, caught_count, best_weight, first_caught_at, last_caught_at FROM ar_bestiary WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String fishId = rs.getString("fish_id");
                        entries.put(fishId, new BestiaryEntry(
                                uuid,
                                fishId,
                                rs.getInt("caught_count"),
                                rs.getDouble("best_weight"),
                                rs.getLong("first_caught_at"),
                                rs.getLong("last_caught_at")
                        ));
                    }
                }
            }
            cache.put(uuid, entries);
            return entries;
        });
    }

    public Map<String, BestiaryEntry> getCachedJournal(UUID uuid) {
        return cache.getOrDefault(uuid, Collections.emptyMap());
    }

    public Optional<BestiaryEntry> getEntry(UUID uuid, String fishId) {
        Map<String, BestiaryEntry> map = cache.get(uuid);
        return map == null ? Optional.empty() : Optional.ofNullable(map.get(fishId));
    }

    public boolean recordCatch(UUID uuid, String fishId, double weight) {
        Map<String, BestiaryEntry> map = cache.computeIfAbsent(uuid, ignored -> new ConcurrentHashMap<>());
        BestiaryEntry existing = map.get(fishId);
        if (existing == null) {
            map.put(fishId, BestiaryEntry.createFirst(uuid, fishId, weight));
            return true; // New discovery
        }
        existing.recordCatch(weight);
        return false;
    }

    public CompletableFuture<Void> flushDirtyAsync() {
        List<BestiaryEntry.Snapshot> snapshots = collectDirtySnapshots();
        if (snapshots.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        return db.runAsync(conn -> saveBatch(conn, snapshots));
    }

    public void flushAllBlocking() {
        List<BestiaryEntry.Snapshot> snapshots = collectDirtySnapshots();
        if (!snapshots.isEmpty()) {
            db.runBlocking(conn -> saveBatch(conn, snapshots));
        }
    }

    public CompletableFuture<Void> evictAndFlushAsync(UUID uuid) {
        Map<String, BestiaryEntry> removed = cache.remove(uuid);
        if (removed == null || removed.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        List<BestiaryEntry.Snapshot> snapshots = new ArrayList<>();
        for (BestiaryEntry entry : removed.values()) {
            if (entry.clearDirtyIfSet()) {
                snapshots.add(entry.snapshot());
            }
        }
        if (snapshots.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        return db.runAsync(conn -> saveBatch(conn, snapshots));
    }

    private List<BestiaryEntry.Snapshot> collectDirtySnapshots() {
        List<BestiaryEntry.Snapshot> snapshots = new ArrayList<>();
        for (Map<String, BestiaryEntry> map : cache.values()) {
            for (BestiaryEntry entry : map.values()) {
                if (entry.clearDirtyIfSet()) {
                    snapshots.add(entry.snapshot());
                }
            }
        }
        return snapshots;
    }

    private void saveBatch(Connection conn, List<BestiaryEntry.Snapshot> snapshots) throws SQLException {
        String sql = SqlDialect.upsertBestiary(db.databaseType());
        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (BestiaryEntry.Snapshot snap : snapshots) {
                ps.setString(1, snap.uuid().toString());
                ps.setString(2, snap.fishId());
                ps.setInt(3, snap.caughtCount());
                ps.setDouble(4, snap.bestWeight());
                ps.setLong(5, snap.firstCaughtAt());
                ps.setLong(6, snap.lastCaughtAt());
                ps.addBatch();
            }
            ps.executeBatch();
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }
}

package com.abyssalreel.database.repository;

import com.abyssalreel.database.DatabaseManager;
import com.abyssalreel.database.SqlDialect;
import com.abyssalreel.database.model.ControlMode;
import com.abyssalreel.database.model.PlayerProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Buffered async repository for player profiles, Fish Token balances, bait state, and controls.
 */
public final class PlayerRepository {

    private final DatabaseManager db;
    private final Map<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();

    public PlayerRepository(DatabaseManager db) {
        this.db = db;
    }

    public Optional<PlayerProfile> getCached(UUID uuid) {
        return Optional.ofNullable(cache.get(uuid));
    }

    public CompletableFuture<PlayerProfile> loadOrCreateAsync(UUID uuid, String username) {
        PlayerProfile cached = cache.get(uuid);
        if (cached != null) {
            cached.setUsername(username);
            return CompletableFuture.completedFuture(cached);
        }

        return db.supplyAsync(conn -> {
            PlayerProfile loaded = loadFromConnection(conn, uuid);
            if (loaded == null) {
                loaded = PlayerProfile.createNew(uuid, username);
                saveBatch(conn, List.of(loaded.snapshot()));
                loaded.clearDirtyIfSet();
            } else {
                loaded.setUsername(username);
            }
            cache.put(uuid, loaded);
            return loaded;
        });
    }

    public CompletableFuture<Optional<PlayerProfile>> findByNameOrUuidAsync(UUID uuid) {
        PlayerProfile cached = cache.get(uuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }
        return db.supplyAsync(conn -> Optional.ofNullable(loadFromConnection(conn, uuid)));
    }

    public CompletableFuture<Boolean> saveOfflineProfileAsync(PlayerProfile profile) {
        return db.supplyAsync(conn -> {
            saveBatch(conn, List.of(profile.snapshot()));
            profile.clearDirtyIfSet();
            return true;
        });
    }

    public CompletableFuture<Void> flushDirtyAsync() {
        List<PlayerProfile.Snapshot> snapshots = collectDirtySnapshots();
        if (snapshots.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        return db.runAsync(conn -> saveBatch(conn, snapshots));
    }

    public void flushAllBlocking() {
        List<PlayerProfile.Snapshot> snapshots = new ArrayList<>();
        for (PlayerProfile profile : cache.values()) {
            if (profile.clearDirtyIfSet()) {
                snapshots.add(profile.snapshot());
            }
        }
        if (!snapshots.isEmpty()) {
            db.runBlocking(conn -> saveBatch(conn, snapshots));
        }
    }

    public CompletableFuture<Void> evictAndFlushAsync(UUID uuid) {
        PlayerProfile removed = cache.remove(uuid);
        if (removed == null || !removed.clearDirtyIfSet()) {
            return CompletableFuture.completedFuture(null);
        }
        PlayerProfile.Snapshot snapshot = removed.snapshot();
        return db.runAsync(conn -> saveBatch(conn, List.of(snapshot)));
    }

    private List<PlayerProfile.Snapshot> collectDirtySnapshots() {
        List<PlayerProfile.Snapshot> snapshots = new ArrayList<>();
        for (PlayerProfile profile : cache.values()) {
            if (profile.clearDirtyIfSet()) {
                snapshots.add(profile.snapshot());
            }
        }
        return snapshots;
    }

    private PlayerProfile loadFromConnection(Connection conn, UUID uuid) throws SQLException {
        String sql = """
                SELECT username, tokens, control_mode, auto_sell, total_caught, total_earned,
                       equipped_bait_id, equipped_bait_amount, updated_at
                FROM ar_players WHERE uuid = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new PlayerProfile(
                        uuid,
                        rs.getString("username"),
                        rs.getLong("tokens"),
                        ControlMode.fromString(rs.getString("control_mode")),
                        rs.getBoolean("auto_sell"),
                        rs.getLong("total_caught"),
                        rs.getLong("total_earned"),
                        rs.getString("equipped_bait_id"),
                        rs.getInt("equipped_bait_amount"),
                        rs.getLong("updated_at")
                );
            }
        }
    }

    private void saveBatch(Connection conn, List<PlayerProfile.Snapshot> snapshots) throws SQLException {
        String sql = SqlDialect.upsertPlayer(db.databaseType());
        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (PlayerProfile.Snapshot snap : snapshots) {
                ps.setString(1, snap.uuid().toString());
                ps.setString(2, snap.username());
                ps.setLong(3, snap.tokens());
                ps.setString(4, snap.controlMode().name());
                ps.setBoolean(5, snap.autoSell());
                ps.setLong(6, snap.totalCaught());
                ps.setLong(7, snap.totalEarned());
                if (snap.equippedBaitId() == null) {
                    ps.setNull(8, java.sql.Types.VARCHAR);
                } else {
                    ps.setString(8, snap.equippedBaitId());
                }
                ps.setInt(9, snap.equippedBaitAmount());
                ps.setLong(10, snap.updatedAt());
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

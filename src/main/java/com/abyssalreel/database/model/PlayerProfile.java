package com.abyssalreel.database.model;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Cached, thread-safe player state persisted periodically via buffered async writes.
 */
public final class PlayerProfile {

    private final UUID uuid;
    private volatile String username;
    private long tokens;
    private ControlMode controlMode;
    private boolean autoSell;
    private long totalCaught;
    private long totalEarned;
    private String equippedBaitId;
    private int equippedBaitAmount;
    private volatile long updatedAt;
    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private final AtomicBoolean newlyCreated = new AtomicBoolean(false);

    public PlayerProfile(
            UUID uuid,
            String username,
            long tokens,
            ControlMode controlMode,
            boolean autoSell,
            long totalCaught,
            long totalEarned,
            String equippedBaitId,
            int equippedBaitAmount,
            long updatedAt
    ) {
        this.uuid = uuid;
        this.username = username;
        this.tokens = Math.max(0L, tokens);
        this.controlMode = controlMode != null ? controlMode : ControlMode.TAP_HOLD;
        this.autoSell = autoSell;
        this.totalCaught = Math.max(0L, totalCaught);
        this.totalEarned = Math.max(0L, totalEarned);
        this.equippedBaitId = equippedBaitId;
        this.equippedBaitAmount = Math.max(0, equippedBaitAmount);
        this.updatedAt = updatedAt;
    }

    public static PlayerProfile createNew(UUID uuid, String username) {
        PlayerProfile profile = new PlayerProfile(
                uuid,
                username,
                0L,
                ControlMode.TAP_HOLD,
                false,
                0L,
                0L,
                null,
                0,
                System.currentTimeMillis()
        );
        profile.newlyCreated.set(true);
        profile.markDirty();
        return profile;
    }

    public boolean consumeNewlyCreated() {
        return newlyCreated.compareAndSet(true, false);
    }

    public UUID uuid() {
        return uuid;
    }

    public String username() {
        return username;
    }

    public void setUsername(String username) {
        if (username != null && !username.equals(this.username)) {
            this.username = username;
            markDirty();
        }
    }

    public synchronized long tokens() {
        return tokens;
    }

    public synchronized void setTokens(long amount) {
        this.tokens = Math.max(0L, amount);
        markDirty();
    }

    public synchronized void addTokens(long delta) {
        if (delta <= 0L) {
            return;
        }
        this.tokens = Math.max(0L, this.tokens + delta);
        this.totalEarned += delta;
        markDirty();
    }

    public synchronized boolean withdrawTokens(long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (this.tokens < amount) {
            return false;
        }
        this.tokens -= amount;
        markDirty();
        return true;
    }

    public synchronized ControlMode controlMode() {
        return controlMode;
    }

    public synchronized void setControlMode(ControlMode controlMode) {
        if (controlMode != null && this.controlMode != controlMode) {
            this.controlMode = controlMode;
            markDirty();
        }
    }

    public synchronized boolean autoSell() {
        return autoSell;
    }

    public synchronized void setAutoSell(boolean autoSell) {
        if (this.autoSell != autoSell) {
            this.autoSell = autoSell;
            markDirty();
        }
    }

    public synchronized long totalCaught() {
        return totalCaught;
    }

    public synchronized void incrementCaught() {
        this.totalCaught++;
        markDirty();
    }

    public synchronized long totalEarned() {
        return totalEarned;
    }

    public synchronized String equippedBaitId() {
        return equippedBaitId;
    }

    public synchronized int equippedBaitAmount() {
        return equippedBaitAmount;
    }

    public synchronized void setEquippedBait(String baitId, int amount) {
        if (baitId == null || baitId.isBlank() || amount <= 0) {
            this.equippedBaitId = null;
            this.equippedBaitAmount = 0;
        } else {
            this.equippedBaitId = baitId;
            this.equippedBaitAmount = amount;
        }
        markDirty();
    }

    public synchronized String consumeOneBait() {
        if (equippedBaitId == null || equippedBaitAmount <= 0) {
            return null;
        }
        String consumed = equippedBaitId;
        equippedBaitAmount--;
        if (equippedBaitAmount <= 0) {
            equippedBaitId = null;
            equippedBaitAmount = 0;
        }
        markDirty();
        return consumed;
    }

    public long updatedAt() {
        return updatedAt;
    }

    public boolean isDirty() {
        return dirty.get();
    }

    public void markDirty() {
        this.updatedAt = System.currentTimeMillis();
        this.dirty.set(true);
    }

    public boolean clearDirtyIfSet() {
        return this.dirty.compareAndSet(true, false);
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(
                uuid,
                username,
                tokens,
                controlMode,
                autoSell,
                totalCaught,
                totalEarned,
                equippedBaitId,
                equippedBaitAmount,
                updatedAt
        );
    }

    public record Snapshot(
            UUID uuid,
            String username,
            long tokens,
            ControlMode controlMode,
            boolean autoSell,
            long totalCaught,
            long totalEarned,
            String equippedBaitId,
            int equippedBaitAmount,
            long updatedAt
    ) {}
}

package com.abyssalreel.database.model;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Per-player journal/bestiary record tracking catches and heaviest weight per fish species.
 */
public final class BestiaryEntry {

    private final UUID uuid;
    private final String fishId;
    private int caughtCount;
    private double bestWeight;
    private final long firstCaughtAt;
    private long lastCaughtAt;
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    public BestiaryEntry(
            UUID uuid,
            String fishId,
            int caughtCount,
            double bestWeight,
            long firstCaughtAt,
            long lastCaughtAt
    ) {
        this.uuid = uuid;
        this.fishId = fishId;
        this.caughtCount = Math.max(0, caughtCount);
        this.bestWeight = Math.max(0.0, bestWeight);
        this.firstCaughtAt = firstCaughtAt;
        this.lastCaughtAt = lastCaughtAt;
    }

    public static BestiaryEntry createFirst(UUID uuid, String fishId, double weight) {
        long now = System.currentTimeMillis();
        BestiaryEntry entry = new BestiaryEntry(uuid, fishId, 1, weight, now, now);
        entry.dirty.set(true);
        return entry;
    }

    public synchronized void recordCatch(double weight) {
        this.caughtCount++;
        if (weight > this.bestWeight) {
            this.bestWeight = weight;
        }
        this.lastCaughtAt = System.currentTimeMillis();
        this.dirty.set(true);
    }

    public UUID uuid() {
        return uuid;
    }

    public String fishId() {
        return fishId;
    }

    public synchronized int caughtCount() {
        return caughtCount;
    }

    public synchronized double bestWeight() {
        return bestWeight;
    }

    public long firstCaughtAt() {
        return firstCaughtAt;
    }

    public synchronized long lastCaughtAt() {
        return lastCaughtAt;
    }

    public boolean isDirty() {
        return dirty.get();
    }

    public boolean clearDirtyIfSet() {
        return dirty.compareAndSet(true, false);
    }

    public void markDirty() {
        dirty.set(true);
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(uuid, fishId, caughtCount, bestWeight, firstCaughtAt, lastCaughtAt);
    }

    public record Snapshot(
            UUID uuid,
            String fishId,
            int caughtCount,
            double bestWeight,
            long firstCaughtAt,
            long lastCaughtAt
    ) {}
}

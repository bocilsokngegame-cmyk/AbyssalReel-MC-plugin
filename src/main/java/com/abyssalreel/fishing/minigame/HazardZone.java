package com.abyssalreel.fishing.minigame;

/**
 * Telegraphed [!] danger zone on the horizontal minigame track (zero HP damage).
 * Flashes for 1.2s (12 two-tick updates) before detonating.
 */
public final class HazardZone {

    private static final double HALF_WIDTH = 4.2;

    private final double centerPos;
    private int warningUpdatesRemaining;
    private int detonationFlashUpdates;
    private boolean detonated;
    private boolean purged;

    public HazardZone(double centerPos) {
        this.centerPos = Math.max(6.0, Math.min(94.0, centerPos));
        this.warningUpdatesRemaining = 12; // 12 * 2 ticks = 24 ticks = 1.2s
        this.detonationFlashUpdates = 2;
        this.detonated = false;
        this.purged = false;
    }

    public double centerPos() {
        return centerPos;
    }

    public boolean isWarning() {
        return !detonated && !purged && warningUpdatesRemaining > 0;
    }

    public boolean isFlashVisible() {
        return isWarning() && (warningUpdatesRemaining % 2 == 0);
    }

    public boolean isDetonated() {
        return detonated;
    }

    public boolean isExpired() {
        return purged || (detonated && detonationFlashUpdates <= 0);
    }

    public void markPurged() {
        this.purged = true;
    }

    /**
     * Advances timer by one 2-tick update. Returns true on the exact update it detonates.
     */
    public boolean tick() {
        if (purged) {
            return false;
        }
        if (!detonated) {
            warningUpdatesRemaining--;
            if (warningUpdatesRemaining <= 0) {
                detonated = true;
                return true;
            }
            return false;
        }
        if (detonationFlashUpdates > 0) {
            detonationFlashUpdates--;
        }
        return false;
    }

    public boolean overlapsBar(double barPos, double barWidth) {
        double hazardMin = centerPos - HALF_WIDTH;
        double hazardMax = centerPos + HALF_WIDTH;
        double barMax = barPos + barWidth;
        return barPos <= hazardMax && barMax >= hazardMin;
    }

    public boolean containsSegment(int segmentIndex, int totalSegments) {
        double segPos = ((segmentIndex + 0.5) / totalSegments) * 100.0;
        return Math.abs(segPos - centerPos) <= HALF_WIDTH;
    }
}

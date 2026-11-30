package com.abyssalreel.fishing.minigame;

/**
 * Holds active Mythical Boss minigame disruption timers (strictly 0 HP damage).
 * Used by Phase 3 HUD/Physics and triggered by Phase 4's 3D Mythical Boss engine.
 */
public final class BossDisruptionState {

    private int inkBlindUpdates;
    private int abyssalPullUpdates;
    private int invertedControlUpdates;
    private int frozenEdgeUpdates;
    private int frenzyDashCheckUpdates;
    private boolean frenzyPenaltyTriggered;

    public void tickDown() {
        if (inkBlindUpdates > 0) {
            inkBlindUpdates--;
        }
        if (abyssalPullUpdates > 0) {
            abyssalPullUpdates--;
        }
        if (invertedControlUpdates > 0) {
            invertedControlUpdates--;
        }
        if (frozenEdgeUpdates > 0) {
            frozenEdgeUpdates--;
        }
        if (frenzyDashCheckUpdates > 0) {
            frenzyDashCheckUpdates--;
        }
    }

    public void triggerInkBlind(int updates) {
        this.inkBlindUpdates = Math.max(this.inkBlindUpdates, updates);
    }

    public void triggerAbyssalPull(int updates) {
        this.abyssalPullUpdates = Math.max(this.abyssalPullUpdates, updates);
    }

    public void triggerInvertedControl(int updates, boolean immune) {
        if (!immune) {
            this.invertedControlUpdates = Math.max(this.invertedControlUpdates, updates);
        }
    }

    public void triggerFrozenEdge(int updates) {
        this.frozenEdgeUpdates = Math.max(this.frozenEdgeUpdates, updates);
    }

    public void triggerFrenzyDashWindow(int updates) {
        this.frenzyDashCheckUpdates = Math.max(this.frenzyDashCheckUpdates, updates);
        this.frenzyPenaltyTriggered = false;
    }

    public boolean isInked() {
        return inkBlindUpdates > 0;
    }

    public boolean isAbyssalPull() {
        return abyssalPullUpdates > 0;
    }

    public boolean isInvertedControl() {
        return invertedControlUpdates > 0;
    }

    public boolean isEdgeFrozen() {
        return frozenEdgeUpdates > 0;
    }

    public boolean isFrenzyCheckActive() {
        return frenzyDashCheckUpdates > 0;
    }

    public boolean consumeFrenzyPenaltyIfExpired(boolean fishInsideBar) {
        if (fishInsideBar) {
            frenzyDashCheckUpdates = 0;
            frenzyPenaltyTriggered = false;
            return false;
        }
        if (frenzyDashCheckUpdates == 1 && !frenzyPenaltyTriggered) {
            frenzyPenaltyTriggered = true;
            return true;
        }
        return false;
    }
}

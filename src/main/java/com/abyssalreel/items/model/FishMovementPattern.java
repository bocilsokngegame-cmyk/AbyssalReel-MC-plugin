package com.abyssalreel.items.model;

/**
 * Horizontal Stardew/Fisch minigame movement archetypes for fish AI.
 */
public enum FishMovementPattern {
    CALM(0.55, 0.05, 0.0),
    STEADY_PULL(0.75, 0.08, 0.05),
    RHYTHMIC_HOP(0.95, 0.14, 0.08),
    ZIG_ZAG(1.15, 0.22, 0.12),
    DART_PAUSE(1.25, 0.28, 0.20),
    HEAVY_WAVE(0.90, 0.12, 0.10),
    ERRATIC_DASH(1.40, 0.35, 0.32),
    CHAOTIC_APEX(1.65, 0.45, 0.45);

    private final double speedFactor;
    private final double directionFlipChance;
    private final double dashChance;

    FishMovementPattern(double speedFactor, double directionFlipChance, double dashChance) {
        this.speedFactor = speedFactor;
        this.directionFlipChance = directionFlipChance;
        this.dashChance = dashChance;
    }

    public double speedFactor() {
        return speedFactor;
    }

    public double directionFlipChance() {
        return directionFlipChance;
    }

    public double dashChance() {
        return dashChance;
    }
}

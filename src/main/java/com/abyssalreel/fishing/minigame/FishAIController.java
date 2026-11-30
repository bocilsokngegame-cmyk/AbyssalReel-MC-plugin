package com.abyssalreel.fishing.minigame;

import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.FishMovementPattern;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodAbilityType;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Target-seeking horizontal fish AI supporting all 8 movement patterns, resilience dampening, and stuns.
 */
public final class FishAIController {

    private final double agility;
    private final FishMovementPattern pattern;

    private double fishPos;
    private double targetPos;
    private double velocity;
    private int pauseUpdates;
    private int frozenUpdates;
    private int updatesSinceDecision;
    private int phaseCounter;

    public FishAIController(
            FishModel fish,
            double effectiveAgility,
            double totalResilience,
            RodAbilityType rodAbility,
            boolean inForestOrRiverBiome
    ) {
        this.pattern = fish.movementPattern();

        // Resilience softens agility up to 50%, plus rod-specific calming passives
        double resilienceDamp = 1.0 - Math.min(0.50, totalResilience / 240.0);
        double adjusted = effectiveAgility * resilienceDamp;

        if (rodAbility == RodAbilityType.NATURE_CALM && inForestOrRiverBiome) {
            adjusted *= 0.90;
        }
        if (rodAbility == RodAbilityType.GRAVITY_WELL
                && (fish.rarity() == RarityTier.MYTHICAL || fish.rarity() == RarityTier.SECRET)) {
            adjusted *= 0.75;
        }

        this.agility = Math.max(0.10, Math.min(1.10, adjusted));
        this.fishPos = 50.0;
        this.targetPos = 50.0;
    }

    public double fishPos() {
        return fishPos;
    }

    public boolean isFrozen() {
        return frozenUpdates > 0;
    }

    public void freezeFor(int updates) {
        this.frozenUpdates = Math.max(this.frozenUpdates, updates);
    }

    /**
     * Forces an immediate boss dash (e.g., Megalodon Frenzy Bite).
     */
    public void forceDashAwayFrom(double barCenter) {
        double next = barCenter < 50.0 ? 86.0 : 14.0;
        this.targetPos = next;
        this.velocity = (next - fishPos) * 0.28;
    }

    /**
     * Advances fish movement by one 2-tick update. Returns true if an erratic dash occurred.
     */
    public boolean tick(DashCanceller dashCanceller) {
        phaseCounter++;
        if (frozenUpdates > 0) {
            frozenUpdates--;
            velocity *= 0.5;
            return false;
        }
        if (pauseUpdates > 0) {
            pauseUpdates--;
            velocity *= 0.7;
            fishPos = clamp(fishPos + velocity, 2.0, 98.0);
            return false;
        }

        updatesSinceDecision++;
        boolean dashed = false;
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        int decisionInterval = Math.max(4, (int) Math.round(14 - agility * 8));
        if (updatesSinceDecision >= decisionInterval || Math.abs(targetPos - fishPos) < 3.0) {
            updatesSinceDecision = 0;

            if (pattern == FishMovementPattern.DART_PAUSE && rng.nextDouble() < 0.35) {
                pauseUpdates = rng.nextInt(3, 8);
                return false;
            }

            if (rng.nextDouble() < pattern.dashChance() * agility) {
                if (dashCanceller != null && dashCanceller.shouldCancelDash()) {
                    return false;
                }
                double jump = (rng.nextBoolean() ? 1.0 : -1.0) * rng.nextDouble(28.0, 52.0);
                targetPos = clamp(fishPos + jump, 4.0, 96.0);
                velocity = Math.signum(targetPos - fishPos) * (4.5 + agility * 4.5);
                dashed = true;
            } else {
                targetPos = pickNextTarget(rng);
            }
        }

        double maxSpeed = (1.6 + agility * 3.8) * pattern.speedFactor();
        double delta = targetPos - fishPos;
        double desiredVel = clamp(delta * (0.14 + agility * 0.12), -maxSpeed, maxSpeed);
        velocity = velocity * 0.55 + desiredVel * 0.45;
        fishPos = clamp(fishPos + velocity, 2.0, 98.0);

        if (fishPos <= 2.0 || fishPos >= 98.0) {
            velocity *= -0.4;
            targetPos = fishPos <= 2.0 ? rng.nextDouble(25.0, 65.0) : rng.nextDouble(35.0, 75.0);
        }
        return dashed;
    }

    private double pickNextTarget(ThreadLocalRandom rng) {
        return switch (pattern) {
            case CALM -> clamp(fishPos + rng.nextDouble(-16.0, 16.0), 12.0, 88.0);
            case STEADY_PULL -> {
                double bias = rng.nextDouble() < 0.65 ? rng.nextDouble(8.0, 26.0) : -rng.nextDouble(6.0, 18.0);
                yield clamp(fishPos + bias, 6.0, 94.0);
            }
            case RHYTHMIC_HOP -> {
                double dir = (phaseCounter / 6) % 2 == 0 ? 1.0 : -1.0;
                yield clamp(fishPos + dir * rng.nextDouble(15.0, 30.0), 8.0, 92.0);
            }
            case ZIG_ZAG -> {
                double dir = fishPos > 50.0 ? -1.0 : 1.0;
                if (rng.nextDouble() < pattern.directionFlipChance()) {
                    dir *= -1.0;
                }
                yield clamp(fishPos + dir * rng.nextDouble(20.0, 42.0), 5.0, 95.0);
            }
            case HEAVY_WAVE -> 50.0 + Math.sin(phaseCounter * 0.18) * 38.0;
            case DART_PAUSE, ERRATIC_DASH, CHAOTIC_APEX -> rng.nextDouble(6.0, 94.0);
        };
    }

    private static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }

    @FunctionalInterface
    public interface DashCanceller {
        boolean shouldCancelDash();
    }
}

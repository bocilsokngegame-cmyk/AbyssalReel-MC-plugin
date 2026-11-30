package com.abyssalreel.items.model;

/**
 * Immutable definition for one of the 26 fishing rods with strict tier-capped stats.
 */
public record RodModel(
        String id,
        String displayName,
        RarityTier tier,
        long tokenPrice,
        double luck,
        double controlMultiplier,
        double lureSpeed,
        double resilience,
        RarityTier maxCatchableRarity,
        RodAbilityType abilityType,
        String abilityName,
        String abilityDescription,
        int customModelData
) {
    /**
     * Combined weighted stat score used to verify strict Tier N < Tier N+1 scaling.
     */
    public double powerScore() {
        return luck + (controlMultiplier - 1.0) * 150.0 + lureSpeed + resilience;
    }
}

package com.abyssalreel.items.model;

import org.bukkit.Material;

/**
 * Immutable definition for an attachable fishing bait consumed 1 per cast.
 */
public record BaitModel(
        String id,
        String displayName,
        RarityTier tier,
        long pricePerTen,
        double luckBonus,
        double lureBonus,
        double resilienceBonus,
        double controlBonus,
        double weightBonusPercent,
        double progressSpeedBonus,
        double mythicalBossChanceBonus,
        Material iconMaterial,
        String description
) {}

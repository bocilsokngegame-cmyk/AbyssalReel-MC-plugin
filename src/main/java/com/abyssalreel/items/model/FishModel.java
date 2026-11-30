package com.abyssalreel.items.model;

import com.abyssalreel.effects.FishEffectProfile;
import org.bukkit.Material;

/**
 * Immutable fish species definition; price, progressDebuff, and agility support live DB overrides.
 */
public record FishModel(
        String id,
        String displayName,
        RarityTier rarity,
        long baseTokenPrice,
        double minWeight,
        double maxWeight,
        double progressSpeedModifier,
        double agility,
        FishMovementPattern movementPattern,
        RarityTier minRodTier,
        FishEffectProfile effectProfile,
        boolean bossMythical,
        boolean globalBroadcast,
        double hazardFrequency,
        Material iconMaterial,
        String lore
) {}

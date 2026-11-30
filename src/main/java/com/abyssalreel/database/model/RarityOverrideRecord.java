package com.abyssalreel.database.model;

/**
 * Live admin-editable override for fish rarity drop weights and minimum rod tier gates.
 */
public record RarityOverrideRecord(
        String rarityId,
        double weight,
        String minRodTier
) {}

package com.abyssalreel.database.model;

/**
 * Live admin-editable override for an individual fish species' sell value and minigame tuning.
 */
public record FishOverrideRecord(
        String fishId,
        long basePrice,
        double progressDebuff,
        double agility
) {}

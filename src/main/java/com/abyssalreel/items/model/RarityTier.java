package com.abyssalreel.items.model;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

import java.util.Locale;

/**
 * Shared progression tier for Rods and rarity classification for Fish and Baits.
 */
public enum RarityTier {
    ORDINARY(0, "Ordinary", NamedTextColor.GRAY, 55.0, false),
    NON_ORDINARY(1, "Unordinary", NamedTextColor.GREEN, 28.0, false),
    RARE(2, "Rare", NamedTextColor.BLUE, 12.0, false),
    EPIC(3, "Epic", NamedTextColor.DARK_PURPLE, 4.0, false),
    LEGENDARY(4, "Legendary", NamedTextColor.GOLD, 0.85, false),
    MYTHICAL(5, "Mythical", NamedTextColor.DARK_RED, 0.25, false),
    SECRET(6, "Secret", NamedTextColor.LIGHT_PURPLE, 0.015, true);

    private final int rank;
    private final String displayName;
    private final TextColor color;
    private final double defaultBaseWeight;
    private final boolean rainbowObfuscated;

    RarityTier(
            int rank,
            String displayName,
            TextColor color,
            double defaultBaseWeight,
            boolean rainbowObfuscated
    ) {
        this.rank = rank;
        this.displayName = displayName;
        this.color = color;
        this.defaultBaseWeight = defaultBaseWeight;
        this.rainbowObfuscated = rainbowObfuscated;
    }

    public int rank() {
        return rank;
    }

    public String displayName() {
        return displayName;
    }

    public TextColor color() {
        return color;
    }

    public double defaultBaseWeight() {
        return defaultBaseWeight;
    }

    public boolean isRainbowObfuscated() {
        return rainbowObfuscated;
    }

    public boolean isAtLeast(RarityTier other) {
        return this.rank >= other.rank;
    }

    public boolean isAtMost(RarityTier other) {
        return this.rank <= other.rank;
    }

    public static RarityTier fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return ORDINARY;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (normalized.equals("UNORDINARY") || normalized.equals("NONORDINARY")) {
            return NON_ORDINARY;
        }
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return ORDINARY;
        }
    }
}

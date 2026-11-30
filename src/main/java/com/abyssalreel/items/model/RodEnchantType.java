package com.abyssalreel.items.model;

import java.util.Locale;

/**
 * Optional rod enchantments purchasable as books and applied onto custom rods via PDC.
 */
public enum RodEnchantType {
    HASTY("Hasty", 3, "Increases Lure Speed (+10% / +20% / +30%)"),
    RESILIENT("Resilient", 3, "Increases Resilience (+15% / +25% / +35%)"),
    STEADY("Steady", 2, "Reduces fish Progress Speed penalty (+10% / +20%)"),
    BLESSED("Blessed", 3, "Increases fish weight & token value (+15% / +30% / +45%)"),
    ABYSSAL_LUCK("Abyssal Luck", 3, "Increases Luck (+10% / +18% / +25%, respects tier caps)");

    private final String displayName;
    private final int maxLevel;
    private final String description;

    RodEnchantType(String displayName, int maxLevel, String description) {
        this.displayName = displayName;
        this.maxLevel = maxLevel;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public String description() {
        return description;
    }

    public String toRoman(int level) {
        return switch (Math.max(1, Math.min(level, maxLevel))) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> String.valueOf(level);
        };
    }

    public static RodEnchantType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}

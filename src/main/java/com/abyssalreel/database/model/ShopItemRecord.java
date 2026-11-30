package com.abyssalreel.database.model;

/**
 * Persistent Fish Token Shop listing managed dynamically via in-game admin commands/GUI.
 */
public record ShopItemRecord(
        String shopId,
        ShopItemType itemType,
        String referenceId,
        String serializedItemBase64,
        long price,
        int globalStock,
        int maxGlobalStock,
        int playerLimit,
        long restockIntervalSeconds,
        long lastRestockAt,
        boolean enabled
) {
    public enum ShopItemType {
        ROD,
        BAIT,
        ENCHANT,
        CUSTOM;

        public static ShopItemType fromString(String value) {
            if (value == null) {
                return CUSTOM;
            }
            try {
                return valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                return CUSTOM;
            }
        }
    }

    public boolean hasUnlimitedGlobalStock() {
        return globalStock < 0;
    }

    public boolean hasUnlimitedPlayerLimit() {
        return playerLimit < 0;
    }
}

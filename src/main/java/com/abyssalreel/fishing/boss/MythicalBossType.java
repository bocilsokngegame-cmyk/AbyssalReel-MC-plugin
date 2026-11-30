package com.abyssalreel.fishing.boss;

import java.util.Locale;
import java.util.Optional;

/**
 * The 5 Mythical 3D Sea Monsters rendered via BlockDisplay/ItemDisplay rigs (<= 1 Chunk, 0 damage).
 */
public enum MythicalBossType {
    KRAKEN("kraken", "Kraken"),
    LEVIATHAN("leviathan", "Leviathan"),
    MEGALODON("megalodon", "Megalodon"),
    BLOOP("bloop", "Bloop"),
    FREEZING_MAMMOTH("freezing_mammoth", "Freezing Mammoth");

    private final String fishId;
    private final String displayName;

    MythicalBossType(String fishId, String displayName) {
        this.fishId = fishId;
        this.displayName = displayName;
    }

    public String fishId() {
        return fishId;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<MythicalBossType> fromId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (MythicalBossType type : values()) {
            if (type.fishId.equals(normalized) || type.name().equalsIgnoreCase(normalized)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}

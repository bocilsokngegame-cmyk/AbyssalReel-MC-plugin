package com.abyssalreel.database.model;

import java.util.Locale;

/**
 * Reeling input modes supporting desktop right-click/tap-hold and Bedrock mobile alternatives.
 */
public enum ControlMode {
    TAP_HOLD("Right-Click / Tap & Hold"),
    SNEAK_HOLD("Sneak / Crouch"),
    TAP_IMPULSE("Click / Tap Impulse");

    private final String displayName;

    ControlMode(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public ControlMode next() {
        ControlMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static ControlMode fromString(String value) {
        if (value == null || value.isBlank()) {
            return TAP_HOLD;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.equals("HOLD_INTERACT")) {
            return TAP_HOLD;
        }
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return TAP_HOLD;
        }
    }
}

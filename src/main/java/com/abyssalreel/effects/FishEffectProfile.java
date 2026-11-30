package com.abyssalreel.effects;

import org.bukkit.Color;
import org.bukkit.Sound;

/**
 * Per-fish visual and audio profile (0 damage, purely cosmetic).
 */
public record FishEffectProfile(
        FishEffectType primaryEffect,
        FishEffectType catchEffect,
        Color dustColor,
        Sound catchSound,
        boolean fireworkOnCatch,
        boolean cosmeticLightning
) {
    public static FishEffectProfile standard(Color color) {
        return new FishEffectProfile(
                FishEffectType.WATER_SPLASH,
                FishEffectType.WATER_SPLASH,
                color,
                Sound.ENTITY_FISHING_BOBBER_SPLASH,
                false,
                false
        );
    }

    public static FishEffectProfile rare(FishEffectType effect, Color color) {
        return new FishEffectProfile(
                effect,
                effect,
                color,
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                false,
                false
        );
    }

    public static FishEffectProfile epic(FishEffectType effect, Color color) {
        return new FishEffectProfile(
                effect,
                effect,
                color,
                Sound.ENTITY_PLAYER_LEVELUP,
                false,
                false
        );
    }

    public static FishEffectProfile legendary(FishEffectType effect, Color color) {
        return new FishEffectProfile(
                effect,
                FishEffectType.GOLDEN_FIREWORK,
                color,
                Sound.UI_TOAST_CHALLENGE_COMPLETE,
                true,
                false
        );
    }

    public static FishEffectProfile mythical(FishEffectType effect, Color color, Sound sound) {
        return new FishEffectProfile(
                effect,
                FishEffectType.ABYSSAL_THUNDER,
                color,
                sound,
                true,
                true
        );
    }

    public static FishEffectProfile secret(FishEffectType effect, Color color) {
        return new FishEffectProfile(
                effect,
                FishEffectType.GOLDEN_FIREWORK,
                color,
                Sound.UI_TOAST_CHALLENGE_COMPLETE,
                true,
                true
        );
    }
}

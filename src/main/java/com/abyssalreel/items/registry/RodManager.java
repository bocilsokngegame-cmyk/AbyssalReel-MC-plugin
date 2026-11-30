package com.abyssalreel.items.registry;

import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodAbilityType;
import com.abyssalreel.items.model.RodModel;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Registry of all 26 progressive fishing rods across 6 tiers with strict Tier N < Tier N+1 scaling.
 */
public final class RodManager {

    private final Map<String, RodModel> rods = new LinkedHashMap<>();

    public RodManager(Logger logger) {
        registerAll();
        verifyStrictTierCaps(logger);
    }

    private void registerAll() {
        // Tier 1: Ordinary (Gray, Max Catch: NON_ORDINARY)
        register(new RodModel("wood_rod", "Wood Rod", RarityTier.ORDINARY, 0L,
                0.0, 1.00, 0.0, 0.0, RarityTier.NON_ORDINARY,
                RodAbilityType.BEGINNERS_GRIP, "Beginner's Grip",
                "Starts minigame catch progress at 25% instead of 20%.", 1001));
        register(new RodModel("plastic_rod", "Plastic Rod", RarityTier.ORDINARY, 120L,
                5.0, 1.05, 5.0, 5.0, RarityTier.NON_ORDINARY,
                RodAbilityType.LIGHTWEIGHT, "Lightweight",
                "Unbreakable frame with faster cast recovery.", 1002));
        register(new RodModel("steel_rod", "Steel Rod", RarityTier.ORDINARY, 350L,
                10.0, 1.10, 10.0, 10.0, RarityTier.NON_ORDINARY,
                RodAbilityType.STURDY_HOOK, "Sturdy Hook",
                "Reduces progress decay by 10% while fish is outside Catch Bar.", 1003));

        // Tier 2: Unordinary (Green, Max Catch: RARE)
        register(new RodModel("iron_rod", "Iron Rod", RarityTier.NON_ORDINARY, 900L,
                18.0, 1.15, 15.0, 15.0, RarityTier.RARE,
                RodAbilityType.HEAVY_SINKER, "Heavy Sinker",
                "Dampens edge bounce on the horizontal Catch Bar.", 1004));
        register(new RodModel("ancient_rod", "Ancient Rod", RarityTier.NON_ORDINARY, 1_600L,
                24.0, 1.18, 18.0, 18.0, RarityTier.RARE,
                RodAbilityType.RELIC_WHISPER, "Relic Whisper",
                "10% chance to grant +20% bonus Fish Tokens on catch.", 1005));
        register(new RodModel("forest_rod", "Forest Rod", RarityTier.NON_ORDINARY, 2_500L,
                30.0, 1.22, 22.0, 22.0, RarityTier.RARE,
                RodAbilityType.NATURE_CALM, "Nature Calm",
                "Fish move 10% calmer in forest and river biomes.", 1006));

        // Tier 3: Rare (Blue, Max Catch: EPIC)
        register(new RodModel("beast_rod", "Beast Rod", RarityTier.RARE, 5_000L,
                40.0, 1.25, 25.0, 25.0, RarityTier.EPIC,
                RodAbilityType.WILD_INSTINCT, "Wild Instinct",
                "+15% chance for Heavy-weight fish (+25% Token value).", 1007));
        register(new RodModel("ice_rod", "Ice Rod", RarityTier.RARE, 7_500L,
                46.0, 1.28, 28.0, 30.0, RarityTier.EPIC,
                RodAbilityType.FROSTBITE, "Frostbite",
                "Every 5s of reeling, freezes fish movement for 0.7s.", 1008));
        register(new RodModel("flame_rod", "Flame Rod", RarityTier.RARE, 10_500L,
                52.0, 1.30, 35.0, 28.0, RarityTier.EPIC,
                RodAbilityType.SCORCHING_LINE, "Scorching Line",
                "Constant +10% Progress Speed bonus during reeling.", 1009));
        register(new RodModel("sweet_rod", "Sweet Rod", RarityTier.RARE, 14_000L,
                58.0, 1.35, 32.0, 34.0, RarityTier.EPIC,
                RodAbilityType.SUGAR_RUSH, "Sugar Rush",
                "Keeping fish inside bar for 3s continuously grants +6% progress.", 1010));
        register(new RodModel("cloud_rod", "Cloud Rod", RarityTier.RARE, 18_500L,
                65.0, 1.40, 38.0, 36.0, RarityTier.EPIC,
                RodAbilityType.FEATHER_DRIFT, "Feather Drift",
                "Smoother Catch Bar acceleration & braking (anti-overshoot).", 1011));

        // Tier 4: Epic (Purple, Max Catch: LEGENDARY)
        register(new RodModel("water_rod", "Water Rod", RarityTier.EPIC, 30_000L,
                78.0, 1.45, 42.0, 40.0, RarityTier.LEGENDARY,
                RodAbilityType.TIDAL_FLOW, "Tidal Flow",
                "+20% bonus Luck during rain or thunderstorms.", 1012));
        register(new RodModel("cyber_rod", "Cyber Rod", RarityTier.EPIC, 42_000L,
                86.0, 1.48, 48.0, 44.0, RarityTier.LEGENDARY,
                RodAbilityType.AUTO_TARGET_ASSIST, "Auto-Target Assist",
                "Subtle magnetic pull on Catch Bar toward nearby fish.", 1013));
        register(new RodModel("night_rod", "Night Rod", RarityTier.EPIC, 56_000L,
                94.0, 1.50, 50.0, 48.0, RarityTier.LEGENDARY,
                RodAbilityType.LUNAR_HUNTER, "Lunar Hunter",
                "+25% Luck & +12% Progress Speed during Minecraft night.", 1014));
        register(new RodModel("ghost_rod", "Ghost Rod", RarityTier.EPIC, 72_000L,
                102.0, 1.55, 52.0, 52.0, RarityTier.LEGENDARY,
                RodAbilityType.PHANTOM_DOUBLE, "Phantom Double",
                "12% chance to duplicate caught fish (excludes Mythical & Secret).", 1015));
        register(new RodModel("lightning_rod", "Lightning Rod", RarityTier.EPIC, 95_000L,
                112.0, 1.58, 60.0, 55.0, RarityTier.LEGENDARY,
                RodAbilityType.VOLT_SLASH, "Volt Slash",
                "15% chance/sec for cosmetic lightning (+5% progress & 0.5s stun).", 1016));

        // Tier 5: Legendary (Yellow, Max Catch: SECRET — unlocks Mythical & Secret)
        register(new RodModel("gold_rod", "Gold Rod", RarityTier.LEGENDARY, 150_000L,
                130.0, 1.62, 62.0, 60.0, RarityTier.SECRET,
                RodAbilityType.MIDAS_TOUCH, "Midas Touch",
                "+35% Fish Token sell value on all catches.", 1017));
        register(new RodModel("platinum_rod", "Platinum Rod", RarityTier.LEGENDARY, 210_000L,
                145.0, 1.68, 66.0, 65.0, RarityTier.SECRET,
                RodAbilityType.PURE_PRECISION, "Pure Precision",
                "Reduces [!] Danger Zone penalty by 40%.", 1018));
        register(new RodModel("oni_demon_rod", "Oni Demon Rod", RarityTier.LEGENDARY, 290_000L,
                160.0, 1.72, 70.0, 70.0, RarityTier.SECRET,
                RodAbilityType.CRIMSON_SLASH, "Crimson Slash",
                "Every 3s triggers a crimson slash (+8% instant progress).", 1019));
        register(new RodModel("celestial_rod", "Celestial Rod", RarityTier.LEGENDARY, 380_000L,
                178.0, 1.78, 75.0, 75.0, RarityTier.SECRET,
                RodAbilityType.STARLIGHT_BLESSING, "Starlight Blessing",
                "Ignores 25% Progress Speed debuff & widens bar above 60% progress.", 1020));
        register(new RodModel("glitch_rod", "Glitch Rod", RarityTier.LEGENDARY, 490_000L,
                195.0, 1.82, 80.0, 80.0, RarityTier.SECRET,
                RodAbilityType.REALITY_WARP, "Reality Warp",
                "20% chance to cancel erratic dashes into +10% free progress.", 1021));

        // Tier 6: Mythical (Crimson, Max Catch: SECRET — Boosted Mythical/Secret & Boss Counters)
        register(new RodModel("death_reaper_rod", "Death Reaper Rod", RarityTier.MYTHICAL, 750_000L,
                225.0, 1.90, 85.0, 88.0, RarityTier.SECRET,
                RodAbilityType.SOUL_HARVEST, "Soul Harvest",
                "Steals +6% progress when fish re-enters bar + +20% Token value.", 1022));
        register(new RodModel("galaxy_rod", "Galaxy Rod", RarityTier.MYTHICAL, 1_050_000L,
                255.0, 1.98, 90.0, 94.0, RarityTier.SECRET,
                RodAbilityType.GRAVITY_WELL, "Gravity Well",
                "Permanently slows Mythical & Secret fish agility by 25%.", 1023));
        register(new RodModel("dark_rod", "Dark Rod", RarityTier.MYTHICAL, 1_400_000L,
                285.0, 2.05, 95.0, 100.0, RarityTier.SECRET,
                RodAbilityType.ABYSSAL_ECLIPSE, "Abyssal Eclipse",
                "Immune to Ink Blindness & Inverted Control + +15% Progress Speed.", 1024));
        register(new RodModel("light_rod", "Light Rod", RarityTier.MYTHICAL, 1_850_000L,
                320.0, 2.15, 100.0, 108.0, RarityTier.SECRET,
                RodAbilityType.RADIANT_PURGE, "Radiant Purge",
                "Purges [!] Hazard Zones into +7% progress + +35% Token value.", 1025));
        register(new RodModel("leviathan_rod", "Leviathan Rod", RarityTier.MYTHICAL, 2_500_000L,
                360.0, 2.25, 110.0, 120.0, RarityTier.SECRET,
                RodAbilityType.SOVEREIGN_OF_THE_DEEP, "Sovereign of the Deep",
                "Ignores 50% boss debuff, 20% Tidal Slash (+12% & 1s freeze), +50% Tokens.", 1026));
    }

    private void register(RodModel rod) {
        rods.put(rod.id(), rod);
    }

    private void verifyStrictTierCaps(Logger logger) {
        RarityTier[] tiers = {
                RarityTier.ORDINARY,
                RarityTier.NON_ORDINARY,
                RarityTier.RARE,
                RarityTier.EPIC,
                RarityTier.LEGENDARY,
                RarityTier.MYTHICAL
        };
        for (int i = 0; i < tiers.length - 1; i++) {
            RarityTier lower = tiers[i];
            RarityTier upper = tiers[i + 1];
            double maxLower = getByTier(lower).stream().mapToDouble(RodModel::powerScore).max().orElse(0.0);
            double minUpper = getByTier(upper).stream().mapToDouble(RodModel::powerScore).min().orElse(Double.MAX_VALUE);
            if (maxLower >= minUpper) {
                throw new IllegalStateException("Strict tier cap violated between " + lower + " and " + upper);
            }
        }
        logger.info("Registered " + rods.size() + " rods; strict Tier N < Tier N+1 scaling verified.");
    }

    public Optional<RodModel> getRod(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(rods.get(id.toLowerCase(Locale.ROOT)));
    }

    public RodModel getStarterRod() {
        return rods.get("wood_rod");
    }

    public Collection<RodModel> getAllRods() {
        return Collections.unmodifiableCollection(rods.values());
    }

    public List<RodModel> getByTier(RarityTier tier) {
        return rods.values().stream()
                .filter(rod -> rod.tier() == tier)
                .toList();
    }
}

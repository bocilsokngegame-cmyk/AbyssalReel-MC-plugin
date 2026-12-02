package com.abyssalreel.items.registry;

import com.abyssalreel.database.model.FishOverrideRecord;
import com.abyssalreel.database.model.RarityOverrideRecord;
import com.abyssalreel.database.repository.OverrideRepository;
import com.abyssalreel.effects.FishEffectProfile;
import com.abyssalreel.effects.FishEffectType;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.FishMovementPattern;
import com.abyssalreel.items.model.RarityTier;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Registry for the complete AbyssalReel fish roster across 7 rarities with live DB override lookups.
 */
public final class FishManager {

    private final OverrideRepository overrides;
    private final Map<String, FishModel> fishes = new LinkedHashMap<>();

    public FishManager(Logger logger, OverrideRepository overrides) {
        this.overrides = overrides;
        registerAll();
        logger.info("Registered " + fishes.size() + " fish species across 7 rarities.");
    }

    private void registerAll() {
        // 1. Ordinary (Gray, ~55% base, Min Rod: ORDINARY, Progress Speed: 0%)
        FishEffectProfile ordinaryFx = FishEffectProfile.standard(Color.GRAY);
        register(new FishModel("cat_fish", "Cat Fish", RarityTier.ORDINARY, 8L,
                0.8, 3.2, 0.00, 0.18, FishMovementPattern.CALM, RarityTier.ORDINARY,
                ordinaryFx, false, false, 0.0, Material.COD,
                "A mellow whisker-twitching bottom feeder."));
        register(new FishModel("nila_fish", "Nila Fish", RarityTier.ORDINARY, 10L,
                0.6, 2.5, 0.00, 0.22, FishMovementPattern.CALM, RarityTier.ORDINARY,
                ordinaryFx, false, false, 0.0, Material.COD,
                "Slides smoothly along warm shallow currents."));
        register(new FishModel("sapu_sapu_fish", "Sapu-Sapu Fish", RarityTier.ORDINARY, 12L,
                1.0, 4.0, 0.00, 0.25, FishMovementPattern.STEADY_PULL, RarityTier.ORDINARY,
                ordinaryFx, false, false, 0.0, Material.COD,
                "Armored river cleaner that clings stubbornly to the left."));
        register(new FishModel("carp_fish", "Carp Fish", RarityTier.ORDINARY, 15L,
                1.5, 5.5, 0.00, 0.24, FishMovementPattern.CALM, RarityTier.ORDINARY,
                ordinaryFx, false, false, 0.0, Material.SALMON,
                "Steady freshwater classic prized by beginner anglers."));

        // 2. Non-Ordinary / Unordinary (Green, ~28% base, Min Rod: ORDINARY, Progress Speed: -10%)
        FishEffectProfile unordinaryFx = FishEffectProfile.standard(Color.LIME);
        register(new FishModel("dori_fish", "Dori Fish", RarityTier.NON_ORDINARY, 28L,
                0.5, 2.2, -0.10, 0.34, FishMovementPattern.RHYTHMIC_HOP, RarityTier.ORDINARY,
                unordinaryFx, false, false, 0.0, Material.TROPICAL_FISH,
                "Nimble reef swimmer with playful lateral hops."));
        register(new FishModel("salmon_fish", "Salmon Fish", RarityTier.NON_ORDINARY, 35L,
                2.0, 7.0, -0.10, 0.38, FishMovementPattern.RHYTHMIC_HOP, RarityTier.ORDINARY,
                unordinaryFx, false, false, 0.0, Material.SALMON,
                "Leaps rhythmically against upstream currents."));
        register(new FishModel("tuna_fish", "Tuna Fish", RarityTier.NON_ORDINARY, 42L,
                8.0, 28.0, -0.10, 0.40, FishMovementPattern.STEADY_PULL, RarityTier.ORDINARY,
                unordinaryFx, false, false, 0.0, Material.COD,
                "Maintains relentless rightward tension on the line."));
        register(new FishModel("gourami_fish", "Gourami Fish", RarityTier.NON_ORDINARY, 48L,
                1.8, 6.2, -0.10, 0.42, FishMovementPattern.DART_PAUSE, RarityTier.ORDINARY,
                unordinaryFx, false, false, 0.0, Material.TROPICAL_FISH,
                "Alternates between calm drifting and sudden bursts."));
        register(new FishModel("snapper_fish", "Snapper Fish", RarityTier.NON_ORDINARY, 55L,
                2.5, 9.5, -0.10, 0.44, FishMovementPattern.ZIG_ZAG, RarityTier.ORDINARY,
                unordinaryFx, false, false, 0.0, Material.SALMON,
                "Snaps sharply across the bar when hooked."));

        // 3. Rare (Blue, ~12% base, Min Rod: UNORDINARY, Progress Speed: -20% to -30%)
        FishEffectProfile rareFx = FishEffectProfile.rare(FishEffectType.WATER_SPLASH, Color.AQUA);
        register(new FishModel("big_sapu_sapu_fish", "Big Sapu-Sapu Fish", RarityTier.RARE, 110L,
                6.0, 18.0, -0.20, 0.48, FishMovementPattern.HEAVY_WAVE, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.COD,
                "Massive armored pleco that anchors heavily on bar edges."));
        register(new FishModel("trevally_fish", "Trevally Fish", RarityTier.RARE, 135L,
                5.0, 16.0, -0.22, 0.54, FishMovementPattern.ZIG_ZAG, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.COD,
                "Fast-striking coastal hunter weaving sharp zig-zags."));
        register(new FishModel("skad_fish", "Skad Fish", RarityTier.RARE, 150L,
                1.5, 5.0, -0.24, 0.56, FishMovementPattern.DART_PAUSE, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.SALMON,
                "Blindingly quick sprints followed by brief recovery pauses."));
        register(new FishModel("silver_fish", "Silver Fish", RarityTier.RARE, 175L,
                1.2, 4.4, -0.25, 0.58, FishMovementPattern.ERRATIC_DASH, RarityTier.NON_ORDINARY,
                FishEffectProfile.rare(FishEffectType.GLITCH_PULSE, Color.SILVER), false, false, 0.0, Material.COD,
                "Shimmers like mercury and teleports short distances on the bar."));
        register(new FishModel("stingray_fish", "Stingray Fish", RarityTier.RARE, 210L,
                12.0, 42.0, -0.26, 0.55, FishMovementPattern.HEAVY_WAVE, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.PHANTOM_MEMBRANE,
                "Glides smoothly across the entire horizontal track."));
        register(new FishModel("nemo_fish", "Nemo Fish", RarityTier.RARE, 240L,
                0.3, 1.1, -0.27, 0.62, FishMovementPattern.ZIG_ZAG, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.TROPICAL_FISH,
                "Tiny reef acrobat darting furiously back and forth."));
        register(new FishModel("mini_whale_fish", "Mini Whale Fish", RarityTier.RARE, 300L,
                45.0, 110.0, -0.28, 0.50, FishMovementPattern.HEAVY_WAVE, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.HEART_OF_THE_SEA,
                "Sends heavy rolling waves across the fishing line."));
        register(new FishModel("grand_carp_fish", "Grand Carp Fish", RarityTier.RARE, 340L,
                14.0, 38.0, -0.30, 0.57, FishMovementPattern.HEAVY_WAVE, RarityTier.NON_ORDINARY,
                rareFx, false, false, 0.0, Material.SALMON,
                "A revered giant carp with wide, rhythmic sweeps."));

        // 4. Epic (Purple, ~4% base, Min Rod: RARE, Progress Speed: -35% to -50%)
        FishEffectProfile epicFx = FishEffectProfile.epic(FishEffectType.INK_BURST, Color.PURPLE);
        register(new FishModel("devils_hole_pupfish", "Devils Hole Pupfish", RarityTier.EPIC, 650L,
                0.2, 0.8, -0.35, 0.68, FishMovementPattern.ERRATIC_DASH, RarityTier.RARE,
                epicFx, false, false, 0.14, Material.TROPICAL_FISH,
                "Tiny subterranean terror that triggers occasional [!] hazards."));
        register(new FishModel("largetooth_sawfish", "Largetooth Sawfish", RarityTier.EPIC, 780L,
                35.0, 95.0, -0.38, 0.70, FishMovementPattern.ERRATIC_DASH, RarityTier.RARE,
                epicFx, false, false, 0.12, Material.COD,
                "Slices left and right with razor-sharp dashes."));
        register(new FishModel("grand_red_arwana_fish", "Grand Red Arwana Fish", RarityTier.EPIC, 920L,
                8.0, 22.0, -0.40, 0.72, FishMovementPattern.ZIG_ZAG, RarityTier.RARE,
                FishEffectProfile.epic(FishEffectType.FLAME_SPARK, Color.RED), false, false, 0.10, Material.TROPICAL_FISH,
                "Crimson scales blaze through the water with fierce resistance."));
        register(new FishModel("baby_leviathan", "Baby Leviathan", RarityTier.EPIC, 1_150L,
                28.0, 74.0, -0.43, 0.74, FishMovementPattern.STEADY_PULL, RarityTier.RARE,
                FishEffectProfile.epic(FishEffectType.WATER_SPLASH, Color.TEAL), false, false, 0.15, Material.PRISMARINE_CRYSTALS,
                "Juvenile sea serpent that summons strong ocean currents."));
        register(new FishModel("frosty_fish", "Frosty Fish", RarityTier.EPIC, 1_300L,
                4.0, 15.0, -0.45, 0.71, FishMovementPattern.DART_PAUSE, RarityTier.RARE,
                FishEffectProfile.epic(FishEffectType.FROST_CRYSTAL, Color.AQUA), false, false, 0.14, Material.PACKED_ICE,
                "Chills the fishing line, momentarily slowing Catch Bar response."));
        register(new FishModel("golden_fish", "Golden Fish", RarityTier.EPIC, 1_650L,
                3.0, 12.0, -0.47, 0.76, FishMovementPattern.ERRATIC_DASH, RarityTier.RARE,
                FishEffectProfile.epic(FishEffectType.GOLDEN_FIREWORK, Color.YELLOW), false, false, 0.12, Material.RAW_GOLD,
                "Glittering prize sought by every Fish Token merchant."));
        register(new FishModel("ferrira_fish", "Ferrira Fish", RarityTier.EPIC, 1_900L,
                11.0, 32.0, -0.50, 0.78, FishMovementPattern.ERRATIC_DASH, RarityTier.RARE,
                epicFx, false, false, 0.18, Material.PUFFERFISH,
                "Unpredictable predator firing periodic [!] danger zones."));

        // 5. Legendary (Yellow, ~0.85% base, Min Rod: EPIC, Progress Speed: -55% to -70%)
        FishEffectProfile legendaryFx = FishEffectProfile.legendary(FishEffectType.GOLDEN_FIREWORK, Color.fromRGB(0xFFD700));
        register(new FishModel("halonso_fish", "Halonso Fish", RarityTier.LEGENDARY, 4_500L,
                18.0, 48.0, -0.55, 0.82, FishMovementPattern.ZIG_ZAG, RarityTier.EPIC,
                legendaryFx, false, false, 0.25, Material.TROPICAL_FISH,
                "Blistering zig-zag swimmer flanked by twin [!] hazards."));
        register(new FishModel("mahseer_fish", "Mahseer Fish", RarityTier.LEGENDARY, 5_500L,
                22.0, 60.0, -0.58, 0.83, FishMovementPattern.STEADY_PULL, RarityTier.EPIC,
                legendaryFx, false, false, 0.22, Material.SALMON,
                "King of rapids whose sheer pull tests every reel."));
        register(new FishModel("theum_peq_fish", "Theum Peq Fish", RarityTier.LEGENDARY, 6_800L,
                9.0, 27.0, -0.62, 0.85, FishMovementPattern.ERRATIC_DASH, RarityTier.EPIC,
                FishEffectProfile.legendary(FishEffectType.GLITCH_PULSE, Color.ORANGE), false, false, 0.26, Material.PUFFERFISH,
                "Unleashes shocking horizontal leaps when cornered."));
        register(new FishModel("toba_wife_fish", "Toba Wife Fish", RarityTier.LEGENDARY, 8_200L,
                15.0, 44.0, -0.65, 0.86, FishMovementPattern.RHYTHMIC_HOP, RarityTier.EPIC,
                FishEffectProfile.legendary(FishEffectType.WATER_SPLASH, Color.AQUA), false, false, 0.28, Material.NAUTILUS_SHELL,
                "Ancient volcanic lake legend shrouded in mist."));
        register(new FishModel("banyu_fish", "Banyu Fish", RarityTier.LEGENDARY, 9_500L,
                20.0, 56.0, -0.68, 0.87, FishMovementPattern.HEAVY_WAVE, RarityTier.EPIC,
                FishEffectProfile.legendary(FishEffectType.WATER_SPLASH, Color.BLUE), false, false, 0.30, Material.HEART_OF_THE_SEA,
                "Commands surging tides that continuously push the Catch Bar."));
        register(new FishModel("wangi_fish", "Wangi Fish", RarityTier.LEGENDARY, 11_500L,
                12.0, 35.0, -0.70, 0.90, FishMovementPattern.CHAOTIC_APEX, RarityTier.EPIC,
                legendaryFx, false, false, 0.32, Material.TROPICAL_FISH,
                "Ultra-agile jewel of the deep with severe progress resistance."));

        // 6. Mythical (Crimson, Min Rod: LEGENDARY, Progress Speed: -75% to -85%, 3D Boss Spawn)
        register(new FishModel("kraken", "Kraken", RarityTier.MYTHICAL, 35_000L,
                320.0, 880.0, -0.75, 0.91, FishMovementPattern.CHAOTIC_APEX, RarityTier.LEGENDARY,
                FishEffectProfile.mythical(FishEffectType.INK_BURST, Color.PURPLE, Sound.ENTITY_ELDER_GUARDIAN_CURSE),
                true, true, 0.42, Material.INK_SAC,
                "Abyssal cephalopod that blinds the bar with ink and slams tentacles."));
        register(new FishModel("leviathan", "Leviathan", RarityTier.MYTHICAL, 48_000L,
                550.0, 1400.0, -0.78, 0.93, FishMovementPattern.HEAVY_WAVE, RarityTier.LEGENDARY,
                FishEffectProfile.mythical(FishEffectType.ABYSSAL_THUNDER, Color.AQUA, Sound.ENTITY_ENDER_DRAGON_GROWL),
                true, true, 0.38, Material.PRISMARINE_SHARD,
                "Bioluminescent sea dragon exerting 2x abyssal gravitational pull."));
        register(new FishModel("megalodon", "Megalodon", RarityTier.MYTHICAL, 62_000L,
                900.0, 2200.0, -0.80, 0.95, FishMovementPattern.ERRATIC_DASH, RarityTier.LEGENDARY,
                FishEffectProfile.mythical(FishEffectType.CRIMSON_AURA, Color.RED, Sound.ENTITY_RAVAGER_ROAR),
                true, true, 0.40, Material.BONE,
                "Prehistoric apex shark with devastating Frenzy Dashes."));
        register(new FishModel("bloop", "Bloop", RarityTier.MYTHICAL, 78_000L,
                1200.0, 3000.0, -0.82, 0.96, FishMovementPattern.CHAOTIC_APEX, RarityTier.LEGENDARY,
                FishEffectProfile.mythical(FishEffectType.SONIC_WAVE, Color.NAVY, Sound.ENTITY_WARDEN_SONIC_BOOM),
                true, true, 0.44, Material.ECHO_SHARD,
                "Deep-trench enigma whose Sonic Boom inverts your reeling controls."));
        register(new FishModel("freezing_mammoth", "Freezing Mammoth", RarityTier.MYTHICAL, 95_000L,
                1500.0, 3600.0, -0.85, 0.97, FishMovementPattern.HEAVY_WAVE, RarityTier.LEGENDARY,
                FishEffectProfile.mythical(FishEffectType.FROST_CRYSTAL, Color.fromRGB(130, 225, 255), Sound.BLOCK_GLASS_BREAK),
                true, true, 0.45, Material.BLUE_ICE,
                "Glacial titan that freezes bar edges with Permafrost Lock."));

        // 7. Secret (Rainbow/Obfuscated, Min Rod: LEGENDARY, Progress Speed: -85% to -90%, Global Broadcast)
        register(new FishModel("agung_fish", "Agung Fish", RarityTier.SECRET, 150_000L,
                77.0, 277.0, -0.85, 0.96, FishMovementPattern.CHAOTIC_APEX, RarityTier.LEGENDARY,
                FishEffectProfile.secret(FishEffectType.GOLDEN_FIREWORK, Color.YELLOW),
                false, true, 0.45, Material.NETHER_STAR,
                "Mythic golden anomaly streaking across the bar at blinding speed."));
        register(new FishModel("soekarno_fish", "Soekarno Fish", RarityTier.SECRET, 200_000L,
                194.5, 450.0, -0.87, 0.97, FishMovementPattern.CHAOTIC_APEX, RarityTier.LEGENDARY,
                FishEffectProfile.secret(FishEffectType.CRIMSON_AURA, Color.RED),
                false, true, 0.50, Material.REDSTONE,
                "Radiates red-and-white energy amid relentless [!] hazard chains."));
        register(new FishModel("katzeer_fish", "Katzeer Fish", RarityTier.SECRET, 250_000L,
                99.9, 555.0, -0.88, 0.98, FishMovementPattern.CHAOTIC_APEX, RarityTier.LEGENDARY,
                FishEffectProfile.secret(FishEffectType.GLITCH_PULSE, Color.FUCHSIA),
                false, true, 0.52, Material.AMETHYST_SHARD,
                "Glitch-warped leviathan blending reality dashes with inverted controls."));
        register(new FishModel("seapul_fish", "Seapul Fish", RarityTier.SECRET, 320_000L,
                500.0, 999.0, -0.90, 1.00, FishMovementPattern.CHAOTIC_APEX, RarityTier.LEGENDARY,
                FishEffectProfile.secret(FishEffectType.ABYSSAL_THUNDER, Color.AQUA),
                false, true, 0.58, Material.DRAGON_BREATH,
                "The ultimate pelagic secret—only master anglers ever reel it in."));
    }

    private void register(FishModel fish) {
        fishes.put(fish.id(), fish);
    }

    public Optional<FishModel> getFish(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(fishes.get(id.toLowerCase(Locale.ROOT)));
    }

    public Collection<FishModel> getAllFish() {
        return Collections.unmodifiableCollection(fishes.values());
    }

    public List<FishModel> getFishByRarity(RarityTier rarity) {
        return fishes.values().stream()
                .filter(f -> f.rarity() == rarity)
                .toList();
    }

    public List<FishModel> getMythicalBosses() {
        return fishes.values().stream()
                .filter(FishModel::bossMythical)
                .toList();
    }

    // --- Live DB Override Lookups ---

    public long getEffectivePrice(FishModel fish) {
        return overrides.getFishOverride(fish.id())
                .map(FishOverrideRecord::basePrice)
                .orElse(fish.baseTokenPrice());
    }

    public double getEffectiveProgressDebuff(FishModel fish) {
        return overrides.getFishOverride(fish.id())
                .map(FishOverrideRecord::progressDebuff)
                .orElse(fish.progressSpeedModifier());
    }

    public double getEffectiveAgility(FishModel fish) {
        return overrides.getFishOverride(fish.id())
                .map(FishOverrideRecord::agility)
                .orElse(fish.agility());
    }

    public double getEffectiveRarityWeight(RarityTier rarity) {
        return overrides.getRarityOverride(rarity.name())
                .map(RarityOverrideRecord::weight)
                .orElse(rarity.defaultBaseWeight());
    }

    public RarityTier getEffectiveMinRodTier(RarityTier rarity) {
        return overrides.getRarityOverride(rarity.name())
                .map(rec -> RarityTier.fromString(rec.minRodTier()))
                .orElse(defaultMinRodTierForRarity(rarity));
    }

    public static RarityTier defaultMinRodTierForRarity(RarityTier rarity) {
        return switch (rarity) {
            case ORDINARY, NON_ORDINARY -> RarityTier.ORDINARY;
            case RARE -> RarityTier.NON_ORDINARY;
            case EPIC -> RarityTier.RARE;
            case LEGENDARY -> RarityTier.EPIC;
            case MYTHICAL, SECRET -> RarityTier.LEGENDARY;
        };
    }
}

package com.abyssalreel.items.registry;

import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodAbilityType;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import org.bukkit.World;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Tier-gated weighted loot roller combining Rod stats, Bait bonuses, Enchants, and DB overrides.
 */
public final class LootTableEngine {

    private final FishManager fishManager;
    private final EnchantManager enchantManager;

    public LootTableEngine(FishManager fishManager, EnchantManager enchantManager) {
        this.fishManager = fishManager;
        this.enchantManager = enchantManager;
    }

    public double computeEffectiveLuck(
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants,
            World world
    ) {
        double luck = rod.luck();
        if (bait != null) {
            luck += bait.luckBonus();
        }
        luck += enchantManager.getAbyssalLuckBonus(enchants);

        if (world != null) {
            if (rod.abilityType() == RodAbilityType.TIDAL_FLOW && (world.hasStorm() || world.isThundering())) {
                luck += 20.0;
            }
            if (rod.abilityType() == RodAbilityType.LUNAR_HUNTER) {
                long time = world.getTime();
                if (time >= 13000L && time <= 23000L) {
                    luck += 25.0;
                }
            }
        }
        return Math.max(0.0, luck);
    }

    public RolledCatch rollCatch(
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants,
            World world
    ) {
        double totalLuck = computeEffectiveLuck(rod, bait, enchants, world);
        RarityTier rolledRarity = rollRarity(rod, bait, totalLuck);

        List<FishModel> candidates = fishManager.getFishByRarity(rolledRarity).stream()
                .filter(fish -> rod.tier().isAtLeast(fish.minRodTier()))
                .toList();

        if (candidates.isEmpty()) {
            candidates = fishManager.getFishByRarity(RarityTier.ORDINARY);
        }

        FishModel selected = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        return buildRolledCatch(selected, rod, bait, enchants);
    }

    private RarityTier rollRarity(RodModel rod, BaitModel bait, double totalLuck) {
        Map<RarityTier, Double> weights = new EnumMap<>(RarityTier.class);
        double luckMultiplier = 1.0 + (totalLuck / 100.0);

        for (RarityTier rarity : RarityTier.values()) {
            if (!rarity.isAtMost(rod.maxCatchableRarity())) {
                continue;
            }
            RarityTier minRodTier = fishManager.getEffectiveMinRodTier(rarity);
            if (!rod.tier().isAtLeast(minRodTier)) {
                continue;
            }
            boolean hasEligibleFish = fishManager.getFishByRarity(rarity).stream()
                    .anyMatch(f -> rod.tier().isAtLeast(f.minRodTier()));
            if (!hasEligibleFish) {
                continue;
            }

            double baseWeight = Math.max(0.0, fishManager.getEffectiveRarityWeight(rarity));
            if (baseWeight <= 0.0) {
                continue;
            }

            double effectiveWeight = switch (rarity) {
                case ORDINARY -> baseWeight / Math.pow(luckMultiplier, 0.25);
                case NON_ORDINARY -> baseWeight * Math.pow(luckMultiplier, 0.20);
                case RARE -> baseWeight * Math.pow(luckMultiplier, 0.48);
                case EPIC -> baseWeight * Math.pow(luckMultiplier, 0.72);
                case LEGENDARY -> baseWeight * Math.pow(luckMultiplier, 0.90);
                case MYTHICAL -> {
                    double w = baseWeight * Math.pow(luckMultiplier, 0.95);
                    if (rod.tier() == RarityTier.MYTHICAL) {
                        w *= 1.75;
                    }
                    if (bait != null && bait.mythicalBossChanceBonus() > 0.0
                            && rod.tier().isAtLeast(RarityTier.LEGENDARY)) {
                        w *= (1.0 + bait.mythicalBossChanceBonus());
                    }
                    yield w;
                }
                case SECRET -> {
                    double w = baseWeight * Math.pow(luckMultiplier, 0.85);
                    if (rod.tier() == RarityTier.MYTHICAL) {
                        w *= 1.75;
                    }
                    yield w;
                }
            };
            weights.put(rarity, effectiveWeight);
        }

        double totalWeight = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (totalWeight <= 0.0) {
            return RarityTier.ORDINARY;
        }

        double roll = ThreadLocalRandom.current().nextDouble(totalWeight);
        double cumulative = 0.0;
        for (Map.Entry<RarityTier, Double> entry : weights.entrySet()) {
            cumulative += entry.getValue();
            if (roll <= cumulative) {
                return entry.getKey();
            }
        }
        return RarityTier.ORDINARY;
    }

    public RolledCatch buildRolledCatch(
            FishModel fish,
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants
    ) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double minW = fish.minWeight();
        double maxW = Math.max(minW, fish.maxWeight());
        double rawWeight = minW + rng.nextDouble() * (maxW - minW);

        double weightMultiplier = 1.0;
        if (bait != null && bait.weightBonusPercent() > 0.0) {
            weightMultiplier += (bait.weightBonusPercent() / 100.0);
        }
        weightMultiplier *= enchantManager.getBlessedWeightMultiplier(enchants);

        boolean heavyProc = rod.abilityType() == RodAbilityType.WILD_INSTINCT && rng.nextDouble() < 0.15;
        if (heavyProc) {
            weightMultiplier *= 1.25;
        }

        double finalWeight = Math.round((rawWeight * weightMultiplier) * 100.0) / 100.0;
        double midWeight = (minW + maxW) * 0.5;
        double sizeScale = midWeight > 0.0 ? Math.max(0.75, Math.min(2.0, finalWeight / midWeight)) : 1.0;

        double priceMultiplier = sizeScale;
        if (heavyProc) {
            priceMultiplier *= 1.25;
        }

        boolean relicProc = false;
        switch (rod.abilityType()) {
            case RELIC_WHISPER -> {
                if (rng.nextDouble() < 0.10) {
                    priceMultiplier *= 1.20;
                    relicProc = true;
                }
            }
            case MIDAS_TOUCH, RADIANT_PURGE -> priceMultiplier *= 1.35;
            case SOUL_HARVEST -> priceMultiplier *= 1.20;
            case SOVEREIGN_OF_THE_DEEP -> priceMultiplier *= 1.50;
            default -> { }
        }

        long basePrice = fishManager.getEffectivePrice(fish);
        long finalValue = Math.max(1L, Math.round(basePrice * priceMultiplier));

        return new RolledCatch(fish, finalWeight, finalValue, heavyProc, relicProc);
    }

    public record RolledCatch(
            FishModel fish,
            double weightKg,
            long tokenValue,
            boolean heavyRoll,
            boolean relicBonusTriggered
    ) {}
}

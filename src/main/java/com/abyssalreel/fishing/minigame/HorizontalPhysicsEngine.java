package com.abyssalreel.fishing.minigame;

import com.abyssalreel.fishing.PlayerControlManager;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RodAbilityType;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Map;

/**
 * Computes horizontal Stardew + Fisch reeling physics at 10 Hz (2 ticks/update).
 */
public final class HorizontalPhysicsEngine {

    private static final double BASE_BAR_WIDTH = 18.0;
    private static final double MIN_BAR_WIDTH = 16.0;
    private static final double MAX_BAR_WIDTH = 42.0;

    private static final double BASE_GAIN_PER_UPDATE = 1.65;
    private static final double MIN_GAIN_PER_UPDATE = 0.35;
    private static final double BASE_DECAY_PER_UPDATE = 0.85;

    private final PlayerControlManager controlManager;
    private final FishManager fishManager;
    private final EnchantManager enchantManager;

    public HorizontalPhysicsEngine(
            PlayerControlManager controlManager,
            FishManager fishManager,
            EnchantManager enchantManager
    ) {
        this.controlManager = controlManager;
        this.fishManager = fishManager;
        this.enchantManager = enchantManager;
    }

    public double computeBarWidth(RodModel rod, BaitModel bait, double progress) {
        double width = BASE_BAR_WIDTH * rod.controlMultiplier();
        if (bait != null && bait.controlBonus() > 0.0) {
            width += bait.controlBonus() * 0.25;
        }
        if (rod.abilityType() == RodAbilityType.STARLIGHT_BLESSING && progress > 60.0) {
            width += 5.0;
        }
        return Math.max(MIN_BAR_WIDTH, Math.min(MAX_BAR_WIDTH, width));
    }

    public double computeEffectiveProgressModifier(
            FishModel fish,
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants,
            World world
    ) {
        double rawDebuff = fishManager.getEffectiveProgressDebuff(fish);
        if (rawDebuff < 0.0) {
            double steadyReduction = enchantManager.getSteadyPenaltyReduction(enchants);
            rawDebuff *= (1.0 - steadyReduction);

            if (rod.abilityType() == RodAbilityType.STARLIGHT_BLESSING) {
                rawDebuff *= 0.75; // Ignores 25% of debuff
            }
            if (rod.abilityType() == RodAbilityType.SOVEREIGN_OF_THE_DEEP && fish.bossMythical()) {
                rawDebuff *= 0.50; // Ignores 50% of boss debuff
            }
        }

        double bonus = 0.0;
        if (bait != null) {
            bonus += bait.progressSpeedBonus() / 100.0;
        }
        if (rod.abilityType() == RodAbilityType.SCORCHING_LINE) {
            bonus += 0.10;
        }
        if (rod.abilityType() == RodAbilityType.LUNAR_HUNTER && world != null) {
            long time = world.getTime();
            if (time >= 13000L && time <= 23000L) {
                bonus += 0.12;
            }
        }
        if (rod.abilityType() == RodAbilityType.ABYSSAL_ECLIPSE) {
            bonus += 0.15;
        }

        return Math.max(-0.90, Math.min(0.60, rawDebuff + bonus));
    }

    public void stepPhysics(MinigameSession session) {
        Player player = session.player();
        RodModel rod = session.rod();
        BaitModel bait = session.bait();
        FishModel fish = session.rolledCatch().fish();
        BossDisruptionState disruptions = session.disruptions();

        double barWidth = computeBarWidth(rod, bait, session.progress());
        session.setBarWidth(barWidth);

        double progressMod = computeEffectiveProgressModifier(
                fish, rod, bait, session.enchants(), player.getWorld()
        );
        session.setEffectiveProgressModifier(progressMod);

        boolean featherDrift = rod.abilityType() == RodAbilityType.FEATHER_DRIFT;
        double accel = featherDrift ? 1.65 : 1.40;
        double gravity = featherDrift ? 1.15 : 1.02;
        if (disruptions.isAbyssalPull()) {
            gravity *= 2.0;
        }

        boolean holdActive = controlManager.isHoldThrustActive(player);
        boolean impulse = controlManager.consumeImpulse(player);
        boolean inverted = disruptions.isInvertedControl();

        double vel = session.barVelocity();
        if (impulse) {
            vel += inverted ? -5.0 : 5.0;
        } else if (holdActive) {
            vel += inverted ? -gravity : accel;
        } else {
            vel += inverted ? accel : -gravity;
        }

        // Subtle magnet assist for Cyber Rod
        if (rod.abilityType() == RodAbilityType.AUTO_TARGET_ASSIST) {
            double barCenter = session.barPos() + (barWidth * 0.5);
            double diff = session.fishAI().fishPos() - barCenter;
            if (Math.abs(diff) <= 15.0) {
                vel += Math.signum(diff) * 0.28;
            }
        }

        // Freezing Mammoth Permafrost Lock slows bar movement near track edges
        double barCenter = session.barPos() + (barWidth * 0.5);
        if (disruptions.isEdgeFrozen() && (barCenter < 22.0 || barCenter > 78.0)) {
            vel *= 0.50;
        }

        double damping = featherDrift ? 0.72 : 0.84;
        vel *= damping;
        vel = Math.max(-7.5, Math.min(7.5, vel));

        double nextPos = session.barPos() + vel;
        double maxPos = 100.0 - barWidth;
        double bounce = rod.abilityType() == RodAbilityType.HEAVY_SINKER ? -0.05 : -0.28;

        if (nextPos <= 0.0) {
            nextPos = 0.0;
            vel = Math.abs(vel) * Math.abs(bounce);
        } else if (nextPos >= maxPos) {
            nextPos = maxPos;
            vel = -Math.abs(vel) * Math.abs(bounce);
        }

        session.setBarPos(nextPos);
        session.setBarVelocity(vel);

        // Progress calculation
        boolean inside = session.isFishInsideBar();
        if (inside) {
            double gain = Math.max(MIN_GAIN_PER_UPDATE, BASE_GAIN_PER_UPDATE * (1.0 + progressMod));
            session.addProgress(gain);
        } else {
            double totalResil = rod.resilience()
                    + (bait != null ? bait.resilienceBonus() : 0.0)
                    + enchantManager.getResilienceBonus(session.enchants());
            double decayFactor = 1.0 - Math.min(0.35, totalResil / 320.0);
            if (rod.abilityType() == RodAbilityType.STURDY_HOOK) {
                decayFactor *= 0.90;
            }
            session.addProgress(-(BASE_DECAY_PER_UPDATE * decayFactor));
        }

        // Megalodon Frenzy Dash penalty if not chased within 0.8s
        if (disruptions.consumeFrenzyPenaltyIfExpired(inside)) {
            session.addProgress(-5.0);
            session.setStatusTag("FRENZY BITE -5%", 8);
        }
    }
}

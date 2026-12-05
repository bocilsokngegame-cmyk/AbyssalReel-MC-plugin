package com.abyssalreel.fishing.minigame;

import com.abyssalreel.effects.FishEffectEngine;
import com.abyssalreel.effects.FishEffectType;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodAbilityType;
import com.abyssalreel.items.registry.LootTableEngine.RolledCatch;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Executes all 26 unique Rod passive and active abilities across the minigame lifecycle.
 */
public final class RodAbilityProcessor {

    private final FishEffectEngine effectEngine;

    public RodAbilityProcessor(FishEffectEngine effectEngine) {
        this.effectEngine = effectEngine;
    }

    public double getInitialProgress(RodAbilityType ability) {
        return ability == RodAbilityType.BEGINNERS_GRIP ? 25.0 : 20.0;
    }

    public void onSessionStart(MinigameSession session) {
        Player player = session.player();
        RodAbilityType ability = session.rod().abilityType();
        if (ability == RodAbilityType.BEGINNERS_GRIP) {
            session.setStatusTag("Grip +5%", 10);
        } else if (ability == RodAbilityType.ABYSSAL_ECLIPSE) {
            session.setStatusTag("Eclipse Shield", 12);
        } else if (ability == RodAbilityType.GRAVITY_WELL
                && session.rolledCatch().fish().rarity().isAtLeast(RarityTier.MYTHICAL)) {
            session.setStatusTag("Gravity Well", 12);
        }
        if (session.rolledCatch().fish().bossMythical()) {
            player.playSound(player.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 0.8f, 0.7f);
        }
    }

    public void onReelTick(MinigameSession session) {
        RodAbilityType ability = session.rod().abilityType();
        Player player = session.player();
        Location fxLoc = session.hook() != null && session.hook().isValid()
                ? session.hook().getLocation()
                : player.getLocation().add(0, 1.0, 0);
        boolean inside = session.isFishInsideBar();
        int update = session.updateCount();

        if (inside) {
            session.incrementInsideBarStreak();
        } else {
            session.resetInsideBarStreak();
        }

        switch (ability) {
            case FROSTBITE -> {
                if (update > 0 && update % 50 == 0) { // Every 5s
                    session.fishAI().freezeFor(7); // 0.7s
                    session.setStatusTag("Frostbite!", 10);
                    effectEngine.playEffect(fxLoc, FishEffectType.FROST_CRYSTAL, Color.AQUA);
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.5f);
                }
            }
            case SUGAR_RUSH -> {
                if (session.insideBarStreak() > 0 && session.insideBarStreak() % 30 == 0) { // 3s continuous
                    session.addProgress(6.0);
                    session.setStatusTag("Sugar Rush +6%", 10);
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.5f);
                }
            }
            case VOLT_SLASH -> {
                if (update > 0 && update % 10 == 0 && ThreadLocalRandom.current().nextDouble() < 0.15) {
                    session.addProgress(5.0);
                    session.fishAI().freezeFor(5); // 0.5s stun
                    session.setStatusTag("Volt Slash +5%", 10);
                    effectEngine.playEffect(fxLoc, FishEffectType.ABYSSAL_THUNDER, Color.YELLOW);
                    player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.45f, 1.5f);
                }
            }
            case CRIMSON_SLASH -> {
                if (update > 0 && update % 30 == 0) { // Every 3s
                    session.addProgress(8.0);
                    session.setStatusTag("Crimson Slash +8%", 10);
                    effectEngine.playEffect(fxLoc, FishEffectType.CRIMSON_AURA, Color.RED);
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 0.9f);
                }
            }
            case SOUL_HARVEST -> {
                if (inside && !session.wasInsideBarLastUpdate() && update > 2
                        && session.tryConsumeSoulHarvestCooldown(25)) {
                    session.addProgress(6.0);
                    session.setStatusTag("Soul Harvest +6%", 10);
                    player.playSound(player.getLocation(), Sound.PARTICLE_SOUL_ESCAPE, 0.8f, 1.2f);
                }
            }
            case RADIANT_PURGE -> {
                if (update % 25 == 0) {
                    for (HazardZone zone : session.hazards()) {
                        if (zone.isWarning()) {
                            zone.markPurged();
                            session.addProgress(7.0);
                            session.setStatusTag("Radiant Purge +7%", 10);
                            effectEngine.playEffect(fxLoc, FishEffectType.GOLDEN_FIREWORK, Color.YELLOW);
                            player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
                            break;
                        }
                    }
                }
            }
            case SOVEREIGN_OF_THE_DEEP -> {
                if (update > 0 && update % 10 == 0 && ThreadLocalRandom.current().nextDouble() < 0.20) {
                    session.addProgress(12.0);
                    session.fishAI().freezeFor(10); // 1.0s freeze
                    session.setStatusTag("Tidal Slash +12%", 10);
                    effectEngine.playEffect(fxLoc, FishEffectType.ABYSSAL_THUNDER, Color.AQUA);
                    player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 0.6f, 1.3f);
                }
            }
            default -> { }
        }

        session.setWasInsideBarLastUpdate(inside);
    }

    public double onHazardDetonate(MinigameSession session, HazardZone zone) {
        RodAbilityType ability = session.rod().abilityType();
        if (ability == RodAbilityType.RADIANT_PURGE) {
            zone.markPurged();
            session.addProgress(7.0);
            session.setStatusTag("Purged +7%", 10);
            session.player().playSound(session.player().getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
            return 0.0;
        }

        double baseDrain = 7.5;
        if (ability == RodAbilityType.PURE_PRECISION) {
            baseDrain *= 0.60; // -40% hazard penalty
        }
        return baseDrain;
    }

    public boolean onFishDash(MinigameSession session) {
        if (session.rod().abilityType() == RodAbilityType.REALITY_WARP
                && ThreadLocalRandom.current().nextDouble() < 0.20) {
            session.addProgress(10.0);
            session.setStatusTag("Reality Warp +10%", 10);
            session.player().playSound(session.player().getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.4f);
            return true; // Dash cancelled!
        }
        return false;
    }

    public void onCatch(MinigameSession session, RolledCatch caught) {
        Player player = session.player();
        RodAbilityType ability = session.rod().abilityType();

        if (ability == RodAbilityType.PHANTOM_DOUBLE
                && caught.fish().rarity() != RarityTier.MYTHICAL
                && caught.fish().rarity() != RarityTier.SECRET
                && ThreadLocalRandom.current().nextDouble() < 0.12) {
            session.setDoubleCatchTriggered(true);
            player.sendMessage(Component.text("Phantom Double! ", NamedTextColor.DARK_PURPLE)
                    .append(Component.text("Your Ghost Rod duplicated the catch!", NamedTextColor.GRAY)));
        }
        if (caught.relicBonusTriggered()) {
            player.sendMessage(Component.text("Relic Whisper! ", NamedTextColor.GREEN)
                    .append(Component.text("+20% Fish Token value on this catch.", NamedTextColor.GRAY)));
        }
        if (caught.heavyRoll()) {
            player.sendMessage(Component.text("Wild Instinct! ", NamedTextColor.BLUE)
                    .append(Component.text("Hooked a Heavy specimen (+25% value).", NamedTextColor.GRAY)));
        }
    }
}

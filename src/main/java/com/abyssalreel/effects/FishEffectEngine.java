package com.abyssalreel.effects;

import com.abyssalreel.items.factory.PDCKeys;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Renders cosmetic particles, sounds, lightning effects, and zero-damage celebration fireworks.
 */
public final class FishEffectEngine implements Listener {

    private final PDCKeys keys;

    public FishEffectEngine(PDCKeys keys) {
        this.keys = keys;
    }

    public void playEffect(Location location, FishEffectType type, Color dustColor) {
        if (location == null || location.getWorld() == null || type == null || type == FishEffectType.NONE) {
            return;
        }
        World world = location.getWorld();
        Color color = dustColor != null ? dustColor : Color.AQUA;

        switch (type) {
            case WATER_SPLASH -> {
                world.spawnParticle(Particle.SPLASH, location, 18, 0.45, 0.35, 0.45, 0.12);
                world.spawnParticle(Particle.BUBBLE, location, 12, 0.35, 0.25, 0.35, 0.05);
            }
            case FROST_CRYSTAL -> {
                world.spawnParticle(Particle.SNOWFLAKE, location, 22, 0.5, 0.5, 0.5, 0.04);
                world.spawnParticle(Particle.DUST, location, 14, 0.4, 0.4, 0.4,
                        new Particle.DustOptions(Color.fromRGB(130, 220, 255), 1.4f));
            }
            case FLAME_SPARK -> {
                world.spawnParticle(Particle.FLAME, location, 18, 0.4, 0.4, 0.4, 0.05);
                world.spawnParticle(Particle.DUST, location, 12, 0.35, 0.35, 0.35,
                        new Particle.DustOptions(Color.ORANGE, 1.4f));
            }
            case INK_BURST -> {
                world.spawnParticle(Particle.SQUID_INK, location, 24, 0.6, 0.5, 0.6, 0.08);
                world.spawnParticle(Particle.DUST, location, 16, 0.4, 0.4, 0.4,
                        new Particle.DustOptions(Color.fromRGB(70, 20, 110), 1.5f));
            }
            case SONIC_WAVE -> {
                world.spawnParticle(Particle.SONIC_BOOM, location, 2, 0.2, 0.2, 0.2, 0.0);
                world.spawnParticle(Particle.BUBBLE_POP, location, 20, 0.6, 0.4, 0.6, 0.08);
            }
            case CRIMSON_AURA -> {
                world.spawnParticle(Particle.CRIMSON_SPORE, location, 26, 0.6, 0.6, 0.6, 0.04);
                world.spawnParticle(Particle.DUST, location, 18, 0.5, 0.5, 0.5,
                        new Particle.DustOptions(Color.fromRGB(200, 20, 40), 1.6f));
            }
            case GLITCH_PULSE -> {
                world.spawnParticle(Particle.ELECTRIC_SPARK, location, 24, 0.55, 0.55, 0.55, 0.15);
                world.spawnParticle(Particle.ENCHANT, location, 24, 0.5, 0.5, 0.5, 0.4);
            }
            case GOLDEN_FIREWORK -> {
                world.spawnParticle(Particle.FIREWORK, location, 28, 0.6, 0.8, 0.6, 0.12);
                world.spawnParticle(Particle.TOTEM_OF_UNDYING, location, 16, 0.4, 0.6, 0.4, 0.25);
            }
            case ABYSSAL_THUNDER -> {
                world.spawnParticle(Particle.ELECTRIC_SPARK, location, 32, 0.7, 0.7, 0.7, 0.2);
                world.spawnParticle(Particle.DUST, location, 22, 0.6, 0.6, 0.6,
                        new Particle.DustOptions(color, 1.7f));
            }
        }
    }

    public void playCatchEffects(Player player, Location effectLocation, FishEffectProfile profile) {
        if (player == null || profile == null) {
            return;
        }
        Location loc = effectLocation != null ? effectLocation : player.getLocation().add(0, 1.0, 0);
        World world = loc.getWorld();
        if (world == null) {
            return;
        }

        playEffect(loc, profile.catchEffect(), profile.dustColor());
        if (profile.catchSound() != null) {
            player.playSound(player.getLocation(), profile.catchSound(), 0.9f, 1.0f);
        }
        if (profile.cosmeticLightning()) {
            world.strikeLightningEffect(loc);
        }
        if (profile.fireworkOnCatch()) {
            spawnCosmeticFirework(loc.clone().add(0, 0.5, 0), profile.dustColor());
        }
    }

    public void playBiteCue(Player player, Location bobberLocation) {
        if (bobberLocation != null && bobberLocation.getWorld() != null) {
            bobberLocation.getWorld().spawnParticle(Particle.SPLASH, bobberLocation, 20, 0.35, 0.25, 0.35, 0.15);
        }
        if (player != null) {
            player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_SPLASH, 1.0f, 1.15f);
        }
    }

    public void spawnCosmeticFirework(Location location, Color color) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        Color primary = color != null ? color : Color.YELLOW;
        location.getWorld().spawn(location, Firework.class, fw -> {
            fw.getPersistentDataContainer().set(keys.cosmeticFirework(), PersistentDataType.BYTE, (byte) 1);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BURST)
                    .withColor(primary, Color.WHITE)
                    .withFade(Color.AQUA)
                    .flicker(true)
                    .trail(false)
                    .build());
            meta.setPower(0);
            fw.setFireworkMeta(meta);
            fw.detonate();
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onCosmeticFireworkDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Firework fw
                && fw.getPersistentDataContainer().has(keys.cosmeticFirework(), PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }
}

package com.abyssalreel.fishing.boss;

import com.abyssalreel.fishing.minigame.MinigameSession;
import com.abyssalreel.fishing.minigame.MinigameSessionManager;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RodAbilityType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spawns, animates, and cleans up 3D Mythical Sea Monster rigs and executes 0-damage boss disruptions.
 */
public final class MythicalBossManager implements MinigameSessionManager.BossLifecycleHook, Listener, AutoCloseable {

    private final Plugin plugin;
    private final MinigameSessionManager sessionManager;
    private final Map<UUID, MythicalBossRig> activeRigs = new ConcurrentHashMap<>();
    private final Map<UUID, MythicalBossRig> previewRigs = new ConcurrentHashMap<>();
    private BukkitTask tickerTask;

    public MythicalBossManager(Plugin plugin, MinigameSessionManager sessionManager) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
    }

    public void start() {
        if (tickerTask != null && !tickerTask.isCancelled()) {
            return;
        }
        this.tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 2L, 2L);
    }

    @Override
    public void onSessionStart(MinigameSession session) {
        FishModel fish = session.rolledCatch().fish();
        if (!fish.bossMythical()) {
            return;
        }
        Optional<MythicalBossType> bossOpt = MythicalBossType.fromId(fish.id());
        if (bossOpt.isEmpty()) {
            return;
        }

        MythicalBossType bossType = bossOpt.get();
        Player player = session.player();
        Location spawnLoc = computeSpawnLocation(player, session);

        despawnSessionRig(player.getUniqueId());
        MythicalBossRig rig = new MythicalBossRig(player.getUniqueId(), bossType, spawnLoc, false);
        rig.spawn();
        activeRigs.put(player.getUniqueId(), rig);

        if (spawnLoc.getWorld() != null) {
            spawnLoc.getWorld().strikeLightningEffect(spawnLoc);
        }
        player.sendMessage(Component.text("A Mythical ", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                .append(Component.text(bossType.displayName(), NamedTextColor.RED, TextDecoration.BOLD))
                .append(Component.text(" emerges from the depths!", NamedTextColor.GRAY)));
    }

    @Override
    public void onSessionEnd(MinigameSession session) {
        despawnSessionRig(session.playerId());
    }

    public boolean spawnPreview(Player admin, String bossId) {
        Optional<MythicalBossType> bossOpt = MythicalBossType.fromId(bossId);
        if (bossOpt.isEmpty()) {
            return false;
        }
        MythicalBossRig existing = previewRigs.remove(admin.getUniqueId());
        if (existing != null) {
            existing.despawn();
        }
        Location loc = computeForwardWaterLocation(admin, 12.0);
        MythicalBossRig rig = new MythicalBossRig(admin.getUniqueId(), bossOpt.get(), loc, true);
        rig.spawn();
        previewRigs.put(admin.getUniqueId(), rig);
        return true;
    }

    private void tickAll() {
        for (Map.Entry<UUID, MythicalBossRig> entry : List.copyOf(activeRigs.entrySet())) {
            UUID uuid = entry.getKey();
            MythicalBossRig rig = entry.getValue();
            Optional<MinigameSession> sessionOpt = sessionManager.getSession(uuid);
            if (sessionOpt.isEmpty() || sessionOpt.get().isEnded()) {
                despawnSessionRig(uuid);
                continue;
            }

            MinigameSession session = sessionOpt.get();
            if (!rig.tick(session.player())) {
                activeRigs.remove(uuid);
                continue;
            }
            applyBossDisruption(session, rig);
        }

        for (Map.Entry<UUID, MythicalBossRig> entry : List.copyOf(previewRigs.entrySet())) {
            Player viewer = Bukkit.getPlayer(entry.getKey());
            if (!entry.getValue().tick(viewer)) {
                previewRigs.remove(entry.getKey());
            }
        }
    }

    private void applyBossDisruption(MinigameSession session, MythicalBossRig rig) {
        int update = session.updateCount();
        if (update <= 15) {
            return;
        }
        Player player = session.player();
        boolean darkImmune = session.rod().abilityType() == RodAbilityType.ABYSSAL_ECLIPSE;

        switch (rig.type()) {
            case KRAKEN -> {
                if (update % 40 == 0) { // Every 4.0s: Ink Blindness (1s = 10 updates) + 2 [!] Tentacle Hazards
                    if (!darkImmune) {
                        session.disruptions().triggerInkBlind(10);
                    }
                    session.spawnBossHazard(2);
                    player.playSound(player.getLocation(), Sound.ENTITY_SQUID_SQUIRT, 0.9f, 0.7f);
                }
            }
            case LEVIATHAN -> {
                if (update % 45 == 0) { // Every 4.5s: Abyssal Pull (2.5s = 25 updates)
                    session.disruptions().triggerAbyssalPull(25);
                    player.playSound(player.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.7f, 0.8f);
                }
            }
            case MEGALODON -> {
                if (update % 35 == 0) { // Every 3.5s: Frenzy Bite dash + 0.8s (8 updates) chase check
                    double barCenter = session.barPos() + session.barWidth() * 0.5;
                    session.fishAI().forceDashAwayFrom(barCenter);
                    session.disruptions().triggerFrenzyDashWindow(8);
                    player.playSound(player.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 0.6f, 1.1f);
                }
            }
            case BLOOP -> {
                if (update % 45 == 0) { // Every 4.5s: Sonic Boom particle + Inverted Control (2s = 20 updates)
                    Location fx = rig.anchorLocation().clone().add(0, 2.0, 0);
                    if (fx.getWorld() != null) {
                        fx.getWorld().spawnParticle(Particle.SONIC_BOOM, fx, 2, 0.5, 0.5, 0.5, 0.0);
                    }
                    session.disruptions().triggerInvertedControl(20, darkImmune);
                    player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.7f, 1.0f);
                }
            }
            case FREEZING_MAMMOTH -> {
                if (update % 40 == 0) { // Every 4.0s: Permafrost Lock on bar edges (3s = 30 updates)
                    session.disruptions().triggerFrozenEdge(30);
                    player.playSound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 0.8f, 0.6f);
                }
            }
        }
    }

    private Location computeSpawnLocation(Player player, MinigameSession session) {
        if (session.hook() != null && session.hook().isValid()) {
            Location hookLoc = session.hook().getLocation().clone();
            Vector dir = hookLoc.toVector().subtract(player.getLocation().toVector()).setY(0);
            if (dir.lengthSquared() > 0.25) {
                dir.normalize();
                double dist = Math.max(10.0, Math.min(14.0, player.getLocation().distance(hookLoc)));
                Location loc = player.getLocation().clone().add(dir.multiply(dist));
                loc.setY(hookLoc.getY());
                return loc;
            }
        }
        return computeForwardWaterLocation(player, 12.0);
    }

    private Location computeForwardWaterLocation(Player player, double distance) {
        Vector dir = player.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 0.01) {
            dir = new Vector(0, 0, 1);
        } else {
            dir.normalize();
        }
        Location loc = player.getLocation().clone().add(dir.multiply(distance));
        loc.setY(player.getLocation().getY());
        return loc;
    }

    private void despawnSessionRig(UUID uuid) {
        MythicalBossRig rig = activeRigs.remove(uuid);
        if (rig != null) {
            rig.despawn();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        despawnSessionRig(uuid);
        MythicalBossRig preview = previewRigs.remove(uuid);
        if (preview != null) {
            preview.despawn();
        }
    }

    @Override
    public void close() {
        if (tickerTask != null && !tickerTask.isCancelled()) {
            tickerTask.cancel();
            tickerTask = null;
        }
        for (MythicalBossRig rig : List.copyOf(activeRigs.values())) {
            rig.despawn();
        }
        activeRigs.clear();
        for (MythicalBossRig rig : List.copyOf(previewRigs.values())) {
            rig.despawn();
        }
        previewRigs.clear();
    }
}

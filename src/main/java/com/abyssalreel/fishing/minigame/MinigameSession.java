package com.abyssalreel.fishing.minigame;

import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.LootTableEngine.RolledCatch;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Live state for a single player's horizontal Stardew + Fisch reeling session.
 */
public final class MinigameSession {

    private final UUID playerId;
    private final Player player;
    private final FishHook hook;
    private final Location castLocation;
    private final RodModel rod;
    private final BaitModel bait;
    private final Map<RodEnchantType, Integer> enchants;
    private final RolledCatch rolledCatch;
    private final FishAIController fishAI;
    private final BossDisruptionState disruptions;
    private final BossBar bossBar;
    private final List<HazardZone> hazards = new ArrayList<>();

    private double barPos;
    private double barWidth;
    private double barVelocity;
    private double progress;
    private double effectiveProgressModifier;

    private int updateCount;
    private int insideBarStreak;
    private boolean wasInsideBarLastUpdate;
    private int hazardCooldownUpdates;
    private int soulHarvestCooldownUpdates;
    private boolean doubleCatchTriggered;
    private boolean ended;
    private String activeStatusTag;
    private int statusTagUpdates;

    public MinigameSession(
            Player player,
            FishHook hook,
            Location castLocation,
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants,
            RolledCatch rolledCatch,
            FishAIController fishAI,
            double initialBarWidth,
            double initialProgress
    ) {
        this.playerId = player.getUniqueId();
        this.player = player;
        this.hook = hook;
        this.castLocation = castLocation.clone();
        this.rod = rod;
        this.bait = bait;
        this.enchants = enchants;
        this.rolledCatch = rolledCatch;
        this.fishAI = fishAI;
        this.disruptions = new BossDisruptionState();
        this.barWidth = initialBarWidth;
        this.barPos = Math.max(0.0, 50.0 - (initialBarWidth * 0.5));
        this.barVelocity = 0.0;
        this.progress = initialProgress;
        this.hazardCooldownUpdates = 18;
        this.bossBar = BossBar.bossBar(
                Component.text("Catch Progress: " + (int) Math.round(initialProgress) + "%"),
                (float) (initialProgress / 100.0),
                BossBar.Color.YELLOW,
                BossBar.Overlay.PROGRESS
        );
    }

    public UUID playerId() { return playerId; }
    public Player player() { return player; }
    public FishHook hook() { return hook; }
    public Location castLocation() { return castLocation; }
    public RodModel rod() { return rod; }
    public BaitModel bait() { return bait; }
    public Map<RodEnchantType, Integer> enchants() { return enchants; }
    public RolledCatch rolledCatch() { return rolledCatch; }
    public FishAIController fishAI() { return fishAI; }
    public BossDisruptionState disruptions() { return disruptions; }
    public BossBar bossBar() { return bossBar; }
    public List<HazardZone> hazards() { return hazards; }

    public double barPos() { return barPos; }
    public void setBarPos(double barPos) { this.barPos = barPos; }

    public double barWidth() { return barWidth; }
    public void setBarWidth(double barWidth) { this.barWidth = barWidth; }

    public double barVelocity() { return barVelocity; }
    public void setBarVelocity(double barVelocity) { this.barVelocity = barVelocity; }
    public void nudgeBarVelocity(double delta) { this.barVelocity += delta; }

    public double progress() { return progress; }
    public void setProgress(double progress) { this.progress = Math.max(0.0, Math.min(100.0, progress)); }
    public void addProgress(double delta) { setProgress(this.progress + delta); }

    public double effectiveProgressModifier() { return effectiveProgressModifier; }
    public void setEffectiveProgressModifier(double mod) { this.effectiveProgressModifier = mod; }

    public int updateCount() { return updateCount; }
    public void incrementUpdateCount() { this.updateCount++; }

    public int insideBarStreak() { return insideBarStreak; }
    public void resetInsideBarStreak() { this.insideBarStreak = 0; }
    public void incrementInsideBarStreak() { this.insideBarStreak++; }

    public boolean wasInsideBarLastUpdate() { return wasInsideBarLastUpdate; }
    public void setWasInsideBarLastUpdate(boolean inside) { this.wasInsideBarLastUpdate = inside; }

    public int hazardCooldownUpdates() { return hazardCooldownUpdates; }
    public void setHazardCooldownUpdates(int updates) { this.hazardCooldownUpdates = updates; }
    public void decrementHazardCooldown() {
        if (hazardCooldownUpdates > 0) {
            hazardCooldownUpdates--;
        }
    }

    public boolean isDoubleCatchTriggered() { return doubleCatchTriggered; }
    public void setDoubleCatchTriggered(boolean triggered) { this.doubleCatchTriggered = triggered; }

    public boolean isEnded() { return ended; }
    public boolean markEnded() {
        if (ended) {
            return false;
        }
        ended = true;
        return true;
    }

    public boolean isFishInsideBar() {
        double fishPos = fishAI.fishPos();
        return fishPos >= barPos - 1.0 && fishPos <= barPos + barWidth + 1.0;
    }

    public void setStatusTag(String tag, int durationUpdates) {
        this.activeStatusTag = tag;
        this.statusTagUpdates = durationUpdates;
    }

    public String currentStatusTag() {
        return statusTagUpdates > 0 ? activeStatusTag : null;
    }

    public void tickStatusTag() {
        if (statusTagUpdates > 0) {
            statusTagUpdates--;
        }
        if (soulHarvestCooldownUpdates > 0) {
            soulHarvestCooldownUpdates--;
        }
    }

    public boolean tryConsumeSoulHarvestCooldown(int cooldownUpdates) {
        if (soulHarvestCooldownUpdates > 0) {
            return false;
        }
        this.soulHarvestCooldownUpdates = cooldownUpdates;
        return true;
    }

    public void spawnHazard(double centerPos) {
        if (hazards.size() < 3) {
            hazards.add(new HazardZone(centerPos));
        }
    }

    public void spawnBossHazard(int count) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            spawnHazard(rng.nextDouble(10.0, 90.0));
        }
    }

    public void cleanupExpiredHazards() {
        Iterator<HazardZone> it = hazards.iterator();
        while (it.hasNext()) {
            if (it.next().isExpired()) {
                it.remove();
            }
        }
    }
}

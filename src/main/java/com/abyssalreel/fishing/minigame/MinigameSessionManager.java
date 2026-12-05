package com.abyssalreel.fishing.minigame;

import com.abyssalreel.database.model.PlayerProfile;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.effects.FishEffectEngine;
import com.abyssalreel.fishing.PlayerControlManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import com.abyssalreel.items.registry.LootTableEngine.RolledCatch;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Coordinates active 10 Hz horizontal minigame sessions, 1.5s bite reaction windows, and catch rewards.
 */
public final class MinigameSessionManager implements AutoCloseable {

    private static final long BITE_WINDOW_MS = 1_500L;
    private static final DecimalFormat WEIGHT_FMT = new DecimalFormat("0.00");

    private final Plugin plugin;
    private final PlayerRepository playerRepository;
    private final JournalRepository journalRepository;
    private final FishManager fishManager;
    private final EnchantManager enchantManager;
    private final AbyssalItemFactory itemFactory;
    private final FishEffectEngine effectEngine;
    private final PlayerControlManager controlManager;
    private final HorizontalPhysicsEngine physicsEngine;
    private final RodAbilityProcessor abilityProcessor;
    private final MinigameHudRenderer hudRenderer;

    private final Map<UUID, MinigameSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<UUID, PendingBite> pendingBites = new ConcurrentHashMap<>();
    private final List<BossLifecycleHook> bossHooks = new ArrayList<>();

    private BukkitTask tickerTask;

    public MinigameSessionManager(
            Plugin plugin,
            PlayerRepository playerRepository,
            JournalRepository journalRepository,
            FishManager fishManager,
            EnchantManager enchantManager,
            AbyssalItemFactory itemFactory,
            FishEffectEngine effectEngine,
            PlayerControlManager controlManager
    ) {
        this.plugin = plugin;
        this.playerRepository = playerRepository;
        this.journalRepository = journalRepository;
        this.fishManager = fishManager;
        this.enchantManager = enchantManager;
        this.itemFactory = itemFactory;
        this.effectEngine = effectEngine;
        this.controlManager = controlManager;
        this.physicsEngine = new HorizontalPhysicsEngine(controlManager, fishManager, enchantManager);
        this.abilityProcessor = new RodAbilityProcessor(effectEngine);
        this.hudRenderer = new MinigameHudRenderer(controlManager);
    }

    public void start() {
        if (tickerTask != null && !tickerTask.isCancelled()) {
            return;
        }
        this.tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAllSessions, 2L, 2L);
    }

    public void registerBossHook(BossLifecycleHook hook) {
        if (hook != null) {
            bossHooks.add(hook);
        }
    }

    public boolean hasActiveSession(UUID uuid) {
        return activeSessions.containsKey(uuid);
    }

    public Optional<MinigameSession> getSession(UUID uuid) {
        return Optional.ofNullable(activeSessions.get(uuid));
    }

    public void registerPendingBite(
            Player player,
            FishHook hook,
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants,
            RolledCatch rolledCatch
    ) {
        pendingBites.put(player.getUniqueId(), new PendingBite(
                hook,
                rod,
                bait,
                enchants,
                rolledCatch,
                System.currentTimeMillis() + BITE_WINDOW_MS
        ));
    }

    public Optional<PendingBite> consumePendingBite(UUID uuid) {
        PendingBite bite = pendingBites.remove(uuid);
        if (bite == null) {
            return Optional.empty();
        }
        if (System.currentTimeMillis() > bite.expiresAtMs()) {
            return Optional.empty();
        }
        return Optional.of(bite);
    }

    public boolean hasExpiredBite(UUID uuid) {
        PendingBite bite = pendingBites.get(uuid);
        if (bite != null && System.currentTimeMillis() > bite.expiresAtMs()) {
            pendingBites.remove(uuid);
            return true;
        }
        return false;
    }

    public void clearPendingBite(UUID uuid) {
        pendingBites.remove(uuid);
    }

    public MinigameSession startSession(Player player, PendingBite bite) {
        cancelSession(player.getUniqueId(), null);
        controlManager.clearInputState(player.getUniqueId());

        FishModel fish = bite.rolledCatch().fish();
        double totalResilience = bite.rod().resilience()
                + (bite.bait() != null ? bite.bait().resilienceBonus() : 0.0)
                + enchantManager.getResilienceBonus(bite.enchants());

        String biomeKey = player.getLocation().getBlock().getBiome().getKey().getKey().toLowerCase(Locale.ROOT);
        boolean inForestOrRiver = biomeKey.contains("forest")
                || biomeKey.contains("river")
                || biomeKey.contains("grove")
                || biomeKey.contains("taiga");

        FishAIController fishAI = new FishAIController(
                fish,
                fishManager.getEffectiveAgility(fish),
                totalResilience,
                bite.rod().abilityType(),
                inForestOrRiver
        );

        double initialProgress = abilityProcessor.getInitialProgress(bite.rod().abilityType());
        double initialBarWidth = physicsEngine.computeBarWidth(bite.rod(), bite.bait(), initialProgress);

        MinigameSession session = new MinigameSession(
                player,
                bite.hook(),
                player.getLocation(),
                bite.rod(),
                bite.bait(),
                bite.enchants(),
                bite.rolledCatch(),
                fishAI,
                initialBarWidth,
                initialProgress
        );

        activeSessions.put(player.getUniqueId(), session);
        player.showBossBar(session.bossBar());
        abilityProcessor.onSessionStart(session);
        for (BossLifecycleHook hook : bossHooks) {
            hook.onSessionStart(session);
        }
        hudRenderer.render(session);
        return session;
    }

    private void tickAllSessions() {
        if (activeSessions.isEmpty()) {
            return;
        }
        for (MinigameSession session : List.copyOf(activeSessions.values())) {
            tickSession(session);
        }
    }

    private void tickSession(MinigameSession session) {
        if (session.isEnded()) {
            return;
        }
        Player player = session.player();
        if (!player.isOnline()) {
            cancelSession(session.playerId(), null);
            return;
        }

        session.incrementUpdateCount();
        session.tickStatusTag();
        session.disruptions().tickDown();

        boolean dashed = session.fishAI().tick(() -> abilityProcessor.onFishDash(session));
        if (dashed) {
            player.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 0.7f, 1.35f);
        }

        physicsEngine.stepPhysics(session);
        tickHazards(session);
        abilityProcessor.onReelTick(session);

        if (session.updateCount() % 4 == 0) {
            Location fxLoc = session.hook() != null && session.hook().isValid()
                    ? session.hook().getLocation()
                    : player.getLocation().add(0, 1.0, 0);
            FishModel fish = session.rolledCatch().fish();
            effectEngine.playEffect(fxLoc, fish.effectProfile().primaryEffect(), fish.effectProfile().dustColor());
        }

        if (session.progress() >= 100.0) {
            completeCatch(session);
        } else if (session.progress() <= 0.0) {
            failCatch(session);
        } else {
            hudRenderer.render(session);
        }
    }

    private void tickHazards(MinigameSession session) {
        FishModel fish = session.rolledCatch().fish();
        double hazardFreq = fish.hazardFrequency();
        if (hazardFreq > 0.0) {
            session.decrementHazardCooldown();
            if (session.hazardCooldownUpdates() <= 0) {
                session.setHazardCooldownUpdates(Math.max(12, (int) Math.round(36 - hazardFreq * 32)));
                if (ThreadLocalRandom.current().nextDouble() < hazardFreq + 0.35) {
                    session.spawnHazard(ThreadLocalRandom.current().nextDouble(10.0, 90.0));
                }
            }
        }

        for (HazardZone zone : session.hazards()) {
            boolean detonatedNow = zone.tick();
            if (detonatedNow && zone.overlapsBar(session.barPos(), session.barWidth())) {
                double drain = abilityProcessor.onHazardDetonate(session, zone);
                if (drain > 0.0) {
                    session.addProgress(-drain);
                    double push = (session.barPos() + session.barWidth() * 0.5) >= zone.centerPos() ? 3.5 : -3.5;
                    session.nudgeBarVelocity(push);
                    session.setStatusTag("HAZARD -" + (int) Math.round(drain) + "%", 8);
                    session.player().playSound(session.player().getLocation(), Sound.BLOCK_ANVIL_LAND, 0.35f, 1.6f);
                }
            }
        }
        session.cleanupExpiredHazards();
    }

    private void completeCatch(MinigameSession session) {
        if (!session.markEnded()) {
            return;
        }
        Player player = session.player();
        Location fxLoc = session.hook() != null && session.hook().isValid()
                ? session.hook().getLocation().clone()
                : player.getLocation().add(0, 1.0, 0);
        cleanupSessionVisuals(session);

        RolledCatch caught = session.rolledCatch();
        FishModel fish = caught.fish();

        abilityProcessor.onCatch(session, caught);

        boolean newDiscovery = journalRepository.recordCatch(player.getUniqueId(), fish.id(), caught.weightKg());
        Optional<PlayerProfile> profileOpt = playerRepository.getCached(player.getUniqueId());
        profileOpt.ifPresent(PlayerProfile::incrementCaught);

        int count = session.isDoubleCatchTriggered() ? 2 : 1;
        boolean autoSold = profileOpt.map(PlayerProfile::autoSell).orElse(false);

        if (autoSold) {
            long totalTokens = caught.tokenValue() * count;
            profileOpt.ifPresent(profile -> profile.addTokens(totalTokens));
            player.sendMessage(Component.text("Auto-Sold ", NamedTextColor.GREEN)
                    .append(Component.text(count + "x " + fish.displayName(), fish.rarity().color()))
                    .append(Component.text(" for +" + totalTokens + " \u26C3 Fish Tokens!", NamedTextColor.GOLD)));
        } else {
            for (int i = 0; i < count; i++) {
                ItemStack fishItem = itemFactory.createFish(fish, caught.weightKg(), caught.tokenValue(), player.getName());
                Map<Integer, ItemStack> overflow = player.getInventory().addItem(fishItem);
                for (ItemStack drop : overflow.values()) {
                    Item dropped = player.getWorld().dropItemNaturally(player.getLocation(), drop);
                    dropped.setOwner(player.getUniqueId());
                }
            }
        }

        effectEngine.playCatchEffects(player, fxLoc, fish.effectProfile());

        player.sendActionBar(Component.text("CAUGHT! ", NamedTextColor.GREEN, TextDecoration.BOLD)
                .append(Component.text(fish.displayName(), fish.rarity().color(), TextDecoration.BOLD))
                .append(Component.text(" (" + WEIGHT_FMT.format(caught.weightKg()) + " kg)", NamedTextColor.GRAY)));

        if (newDiscovery) {
            player.sendMessage(Component.text("New Bestiary Discovery: ", NamedTextColor.AQUA)
                    .append(Component.text(fish.displayName(), fish.rarity().color(), TextDecoration.BOLD)));
        }

        if (fish.globalBroadcast()) {
            Bukkit.broadcast(Component.text("[AbyssalReel] ", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .append(Component.text(player.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(" reeled in a ", NamedTextColor.GRAY))
                    .append(Component.text(fish.rarity().displayName() + " ", fish.rarity().color(), TextDecoration.BOLD))
                    .append(Component.text(fish.displayName(), fish.rarity().color(), TextDecoration.BOLD))
                    .append(Component.text(" (" + WEIGHT_FMT.format(caught.weightKg()) + " kg)!", NamedTextColor.GRAY)));
        }
    }

    private void failCatch(MinigameSession session) {
        if (!session.markEnded()) {
            return;
        }
        cleanupSessionVisuals(session);
        Player player = session.player();
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 0.9f);
        player.sendActionBar(Component.text("Line Snapped! The fish escaped...", NamedTextColor.RED));
    }

    public void cancelSession(UUID uuid, String reason) {
        MinigameSession session = activeSessions.remove(uuid);
        if (session == null || !session.markEnded()) {
            return;
        }
        cleanupSessionVisuals(session);
        if (reason != null && !reason.isBlank() && session.player().isOnline()) {
            session.player().sendActionBar(Component.text(reason, NamedTextColor.RED));
        }
    }

    private void cleanupSessionVisuals(MinigameSession session) {
        activeSessions.remove(session.playerId());
        controlManager.clearInputState(session.playerId());
        session.player().hideBossBar(session.bossBar());
        if (session.hook() != null && session.hook().isValid()) {
            session.hook().remove();
        }
        for (BossLifecycleHook hook : bossHooks) {
            hook.onSessionEnd(session);
        }
    }

    @Override
    public void close() {
        if (tickerTask != null && !tickerTask.isCancelled()) {
            tickerTask.cancel();
            tickerTask = null;
        }
        for (UUID uuid : List.copyOf(activeSessions.keySet())) {
            cancelSession(uuid, "Fishing session ended.");
        }
        pendingBites.clear();
    }

    public record PendingBite(
            FishHook hook,
            RodModel rod,
            BaitModel bait,
            Map<RodEnchantType, Integer> enchants,
            RolledCatch rolledCatch,
            long expiresAtMs
    ) {}

    public interface BossLifecycleHook {
        void onSessionStart(MinigameSession session);
        void onSessionEnd(MinigameSession session);
    }
}

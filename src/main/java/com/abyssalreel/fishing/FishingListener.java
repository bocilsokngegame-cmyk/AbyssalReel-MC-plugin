package com.abyssalreel.fishing;

import com.abyssalreel.effects.FishEffectEngine;
import com.abyssalreel.fishing.minigame.MinigameSessionManager;
import com.abyssalreel.fishing.minigame.MinigameSessionManager.PendingBite;
import com.abyssalreel.hooks.PermissionNodes;
import com.abyssalreel.hooks.PlatformHookManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.factory.PDCKeys;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.RodAbilityType;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.LootTableEngine;
import com.abyssalreel.items.registry.LootTableEngine.RolledCatch;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Handles AbyssalReel rod casting, Lure wait reduction, 1.5s bite cues, and reeling input events.
 */
public final class FishingListener implements Listener {

    private final PDCKeys keys;
    private final PlatformHookManager hooks;
    private final AbyssalItemFactory itemFactory;
    private final BaitManager baitManager;
    private final EnchantManager enchantManager;
    private final LootTableEngine lootTableEngine;
    private final FishEffectEngine effectEngine;
    private final PlayerControlManager controlManager;
    private final AntiExploitListener antiExploit;
    private final MinigameSessionManager sessionManager;

    public FishingListener(
            PDCKeys keys,
            PlatformHookManager hooks,
            AbyssalItemFactory itemFactory,
            BaitManager baitManager,
            EnchantManager enchantManager,
            LootTableEngine lootTableEngine,
            FishEffectEngine effectEngine,
            PlayerControlManager controlManager,
            AntiExploitListener antiExploit,
            MinigameSessionManager sessionManager
    ) {
        this.keys = keys;
        this.hooks = hooks;
        this.itemFactory = itemFactory;
        this.baitManager = baitManager;
        this.enchantManager = enchantManager;
        this.lootTableEngine = lootTableEngine;
        this.effectEngine = effectEngine;
        this.controlManager = controlManager;
        this.antiExploit = antiExploit;
        this.sessionManager = sessionManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        ItemStack rodItem = resolveHeldRod(player);
        if (rodItem == null) {
            return;
        }
        Optional<RodModel> rodOpt = itemFactory.getRod(rodItem);
        if (rodOpt.isEmpty()) {
            return;
        }
        RodModel rod = rodOpt.get();

        switch (event.getState()) {
            case FISHING -> handleCast(event, player, rodItem, rod);
            case BITE -> handleBite(event, player, rodItem, rod);
            case REEL_IN, CAUGHT_FISH, IN_GROUND, FAILED_ATTEMPT -> handleReelAttempt(event, player);
            default -> { }
        }
    }

    private void handleCast(PlayerFishEvent event, Player player, ItemStack rodItem, RodModel rod) {
        if (!hooks.luckPerms().hasPermission(player, PermissionNodes.USE)) {
            event.setCancelled(true);
            player.sendMessage(Component.text("You lack permission (" + PermissionNodes.USE + ") to fish with AbyssalReel rods.", NamedTextColor.RED));
            return;
        }
        if (sessionManager.hasActiveSession(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if (!antiExploit.validateCast(player)) {
            event.setCancelled(true);
            return;
        }

        sessionManager.clearPendingBite(player.getUniqueId());

        BaitModel bait = baitManager.getAttachedBait(rodItem, keys)
                .map(BaitManager.AttachedBait::bait)
                .orElse(null);
        Map<RodEnchantType, Integer> enchants = enchantManager.readEnchants(rodItem, keys);

        double lureSpeed = rod.lureSpeed()
                + (bait != null ? bait.lureBonus() : 0.0)
                + enchantManager.getLureBonus(enchants)
                + (rod.abilityType() == RodAbilityType.LIGHTWEIGHT ? 10.0 : 0.0);

        double waitMultiplier = 1.0 / (1.0 + Math.max(0.0, lureSpeed) / 100.0);
        int minWait = Math.max(15, (int) Math.round(80 * waitMultiplier));
        int maxWait = Math.max(minWait + 15, (int) Math.round(320 * waitMultiplier));

        FishHook hook = event.getHook();
        hook.setMinWaitTime(minWait);
        hook.setMaxWaitTime(maxWait);
    }

    private void handleBite(PlayerFishEvent event, Player player, ItemStack rodItem, RodModel rod) {
        if (sessionManager.hasActiveSession(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        BaitModel consumedBait = baitManager.consumeBaitOnRod(rodItem, keys).orElse(null);
        if (consumedBait != null) {
            itemFactory.refreshRodLore(rodItem);
        }

        Map<RodEnchantType, Integer> enchants = enchantManager.readEnchants(rodItem, keys);
        RolledCatch rolled = lootTableEngine.rollCatch(rod, consumedBait, enchants, player.getWorld());

        sessionManager.registerPendingBite(player, event.getHook(), rod, consumedBait, enchants, rolled);
        effectEngine.playBiteCue(player, event.getHook().getLocation());

        Title title = Title.title(
                Component.text("! TARIK !", NamedTextColor.GOLD, TextDecoration.BOLD),
                Component.text("Klik Kanan / Tap sekarang!", NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1100), Duration.ofMillis(200))
        );
        player.showTitle(title);
    }

    private void handleReelAttempt(PlayerFishEvent event, Player player) {
        if (sessionManager.hasActiveSession(player.getUniqueId())) {
            event.setCancelled(true);
            controlManager.recordInteractInput(player);
            return;
        }

        Optional<PendingBite> biteOpt = sessionManager.consumePendingBite(player.getUniqueId());
        if (biteOpt.isPresent()) {
            event.setCancelled(true);
            if (event.getCaught() != null) {
                event.getCaught().remove();
            }
            event.setExpToDrop(0);
            sessionManager.startSession(player, biteOpt.get());
            return;
        }

        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            event.setCancelled(true);
            if (event.getCaught() != null) {
                event.getCaught().remove();
            }
            event.setExpToDrop(0);
            if (event.getHook().isValid()) {
                event.getHook().remove();
            }
            if (sessionManager.hasExpiredBite(player.getUniqueId())) {
                player.sendActionBar(Component.text("Terlambat! Ikan kabur.", NamedTextColor.RED));
            }
            return;
        }

        if (sessionManager.hasExpiredBite(player.getUniqueId())) {
            player.sendActionBar(Component.text("Terlambat! Ikan kabur.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR
                && action != Action.RIGHT_CLICK_BLOCK
                && action != Action.LEFT_CLICK_AIR
                && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!sessionManager.hasActiveSession(player.getUniqueId())) {
            return;
        }
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            controlManager.recordInteractInput(player);
        } else if (controlManager.getControlMode(player) == com.abyssalreel.database.model.ControlMode.TAP_IMPULSE) {
            controlManager.recordInteractInput(player);
        }
    }

    private ItemStack resolveHeldRod(Player player) {
        ItemStack main = player.getInventory().getItemInMainHand();
        if (itemFactory.isAbyssalRod(main)) {
            return main;
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (itemFactory.isAbyssalRod(off)) {
            return off;
        }
        return null;
    }
}

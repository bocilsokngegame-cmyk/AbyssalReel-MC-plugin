package com.abyssalreel.core;

import com.abyssalreel.database.model.ControlMode;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.database.repository.ShopRepository;
import com.abyssalreel.hooks.FloodgateHook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles async preloading of player database records on login, Bedrock default control setup,
 * cleanup when login is disallowed, and flush/eviction on quit.
 */
public final class PlayerLifecycleListener implements Listener {

    private final Logger logger;
    private final PlayerRepository playerRepository;
    private final JournalRepository journalRepository;
    private final ShopRepository shopRepository;
    private final FloodgateHook floodgateHook;

    public PlayerLifecycleListener(
            Logger logger,
            PlayerRepository playerRepository,
            JournalRepository journalRepository,
            ShopRepository shopRepository,
            FloodgateHook floodgateHook
    ) {
        this.logger = logger;
        this.playerRepository = playerRepository;
        this.journalRepository = journalRepository;
        this.shopRepository = shopRepository;
        this.floodgateHook = floodgateHook;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID uuid = event.getUniqueId();
        String name = event.getName();
        try {
            playerRepository.loadOrCreateAsync(uuid, name).join();
            journalRepository.loadPlayerJournalAsync(uuid).join();
            shopRepository.loadPlayerPurchasesAsync(uuid).join();
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Failed preloading data for player " + name, ex);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            UUID uuid = event.getPlayer().getUniqueId();
            playerRepository.evictAndFlushAsync(uuid);
            journalRepository.evictAndFlushAsync(uuid);
            shopRepository.evictPlayerPurchases(uuid);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        var cachedOpt = playerRepository.getCached(uuid);
        if (cachedOpt.isEmpty()) {
            playerRepository.loadOrCreateAsync(uuid, player.getName()).thenAccept(profile -> {
                if (profile.consumeNewlyCreated() && floodgateHook.isBedrockPlayer(player)) {
                    profile.setControlMode(ControlMode.SNEAK_HOLD);
                }
            });
            journalRepository.loadPlayerJournalAsync(uuid);
            shopRepository.loadPlayerPurchasesAsync(uuid);
        } else {
            var profile = cachedOpt.get();
            if (profile.consumeNewlyCreated() && floodgateHook.isBedrockPlayer(player)) {
                profile.setControlMode(ControlMode.SNEAK_HOLD);
                player.sendMessage(Component.text("[AbyssalReel] ", NamedTextColor.AQUA)
                        .append(Component.text("Bedrock detected: Reeling controls defaulted to Sneak/Crouch (/fish controls to change).", NamedTextColor.GRAY)));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        playerRepository.evictAndFlushAsync(uuid);
        journalRepository.evictAndFlushAsync(uuid);
        shopRepository.evictPlayerPurchases(uuid);
    }
}

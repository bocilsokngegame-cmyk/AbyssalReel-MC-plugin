package com.abyssalreel.core;

import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.database.repository.ShopRepository;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles async preloading of player database records on login and clean flush/eviction on quit.
 */
public final class PlayerLifecycleListener implements Listener {

    private final Logger logger;
    private final PlayerRepository playerRepository;
    private final JournalRepository journalRepository;
    private final ShopRepository shopRepository;

    public PlayerLifecycleListener(
            Logger logger,
            PlayerRepository playerRepository,
            JournalRepository journalRepository,
            ShopRepository shopRepository
    ) {
        this.logger = logger;
        this.playerRepository = playerRepository;
        this.journalRepository = journalRepository;
        this.shopRepository = shopRepository;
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
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (playerRepository.getCached(player.getUniqueId()).isEmpty()) {
            playerRepository.loadOrCreateAsync(player.getUniqueId(), player.getName());
            journalRepository.loadPlayerJournalAsync(player.getUniqueId());
            shopRepository.loadPlayerPurchasesAsync(player.getUniqueId());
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

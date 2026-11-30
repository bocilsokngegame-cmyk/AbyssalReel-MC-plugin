package com.abyssalreel.hooks;

import com.abyssalreel.database.model.PlayerProfile;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.items.registry.FishManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Logger;

/**
 * Safe PlaceholderAPI integration without requiring PlaceholderAPI at runtime.
 */
public final class PlaceholderHook {

    private PlaceholderHook() {}

    public static void registerIfPresent(
            Plugin plugin,
            Logger logger,
            PlayerRepository playerRepository,
            JournalRepository journalRepository,
            FishManager fishManager,
            TokenManager tokenManager
    ) {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return;
        }
        new ExpansionBridge(plugin, playerRepository, journalRepository, fishManager, tokenManager).register();
        logger.info("Registered PlaceholderAPI expansion (%abyssalreel_*%).");
    }

    private static final class ExpansionBridge extends PlaceholderExpansion {
        private final Plugin plugin;
        private final PlayerRepository playerRepository;
        private final JournalRepository journalRepository;
        private final FishManager fishManager;
        private final TokenManager tokenManager;

        private ExpansionBridge(
                Plugin plugin,
                PlayerRepository playerRepository,
                JournalRepository journalRepository,
                FishManager fishManager,
                TokenManager tokenManager
        ) {
            this.plugin = plugin;
            this.playerRepository = playerRepository;
            this.journalRepository = journalRepository;
            this.fishManager = fishManager;
            this.tokenManager = tokenManager;
        }

        @Override
        public @NotNull String getIdentifier() {
            return "abyssalreel";
        }

        @Override
        public @NotNull String getAuthor() {
            return "AbyssalReel";
        }

        @Override
        public @NotNull String getVersion() {
            return plugin.getPluginMeta().getVersion();
        }

        @Override
        public boolean persist() {
            return true;
        }

        @Override
        public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
            if (player == null) {
                return "";
            }
            return switch (params.toLowerCase()) {
                case "tokens" -> String.valueOf(tokenManager.getTokens(player.getUniqueId()));
                case "tokens_formatted" -> TokenManager.format(tokenManager.getTokens(player.getUniqueId()));
                case "caught" -> String.valueOf(playerRepository.getCached(player.getUniqueId())
                        .map(PlayerProfile::totalCaught).orElse(0L));
                case "journal_unlocked" -> String.valueOf(journalRepository.getCachedJournal(player.getUniqueId()).size());
                case "journal_total" -> String.valueOf(fishManager.getAllFish().size());
                case "controls" -> playerRepository.getCached(player.getUniqueId())
                        .map(p -> p.controlMode().displayName()).orElse("Right-Click / Tap & Hold");
                default -> null;
            };
        }
    }
}

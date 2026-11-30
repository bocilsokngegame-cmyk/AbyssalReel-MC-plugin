package com.abyssalreel.economy;

import com.abyssalreel.database.model.PlayerProfile;
import com.abyssalreel.database.repository.PlayerRepository;
import org.bukkit.OfflinePlayer;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Standalone Fish Token currency manager backed by PlayerRepository (zero Vault dependency).
 */
public final class TokenManager {

    private static final NumberFormat NUMBER_FMT = NumberFormat.getIntegerInstance(Locale.US);

    private final PlayerRepository playerRepository;

    public TokenManager(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public long getTokens(UUID uuid) {
        return playerRepository.getCached(uuid).map(PlayerProfile::tokens).orElse(0L);
    }

    public CompletableFuture<Optional<Long>> getTokensAsync(OfflinePlayer target) {
        UUID uuid = target.getUniqueId();
        Optional<PlayerProfile> cached = playerRepository.getCached(uuid);
        if (cached.isPresent()) {
            return CompletableFuture.completedFuture(Optional.of(cached.get().tokens()));
        }
        return playerRepository.findByNameOrUuidAsync(uuid)
                .thenApply(opt -> opt.map(PlayerProfile::tokens));
    }

    public boolean hasTokens(UUID uuid, long amount) {
        return amount <= 0L || getTokens(uuid) >= amount;
    }

    public void addTokens(UUID uuid, long amount) {
        if (amount <= 0L) {
            return;
        }
        playerRepository.getCached(uuid).ifPresent(profile -> profile.addTokens(amount));
    }

    public boolean withdrawTokens(UUID uuid, long amount) {
        if (amount <= 0L) {
            return true;
        }
        Optional<PlayerProfile> cached = playerRepository.getCached(uuid);
        return cached.map(profile -> profile.withdrawTokens(amount)).orElse(false);
    }

    public CompletableFuture<Boolean> giveTokensAsync(OfflinePlayer target, long amount) {
        if (amount <= 0L) {
            return CompletableFuture.completedFuture(false);
        }
        UUID uuid = target.getUniqueId();
        Optional<PlayerProfile> cached = playerRepository.getCached(uuid);
        if (cached.isPresent()) {
            cached.get().addTokens(amount);
            return CompletableFuture.completedFuture(true);
        }
        return modifyOfflineAsync(target, profile -> profile.addTokens(amount));
    }

    public CompletableFuture<Boolean> takeTokensAsync(OfflinePlayer target, long amount) {
        if (amount <= 0L) {
            return CompletableFuture.completedFuture(false);
        }
        UUID uuid = target.getUniqueId();
        Optional<PlayerProfile> cached = playerRepository.getCached(uuid);
        if (cached.isPresent()) {
            return CompletableFuture.completedFuture(cached.get().withdrawTokens(amount));
        }
        return playerRepository.findByNameOrUuidAsync(uuid).thenCompose(opt -> {
            if (opt.isEmpty()) {
                return CompletableFuture.completedFuture(false);
            }
            PlayerProfile profile = opt.get();
            if (!profile.withdrawTokens(amount)) {
                return CompletableFuture.completedFuture(false);
            }
            return playerRepository.saveOfflineProfileAsync(profile);
        });
    }

    public CompletableFuture<Boolean> setTokensAsync(OfflinePlayer target, long amount) {
        long clamped = Math.max(0L, amount);
        UUID uuid = target.getUniqueId();
        Optional<PlayerProfile> cached = playerRepository.getCached(uuid);
        if (cached.isPresent()) {
            cached.get().setTokens(clamped);
            return CompletableFuture.completedFuture(true);
        }
        return modifyOfflineAsync(target, profile -> profile.setTokens(clamped));
    }

    private CompletableFuture<Boolean> modifyOfflineAsync(OfflinePlayer target, java.util.function.Consumer<PlayerProfile> action) {
        UUID uuid = target.getUniqueId();
        String name = target.getName() != null ? target.getName() : uuid.toString();
        return playerRepository.findByNameOrUuidAsync(uuid).thenCompose(opt -> {
            PlayerProfile profile = opt.orElseGet(() -> PlayerProfile.createNew(uuid, name));
            action.accept(profile);
            return playerRepository.saveOfflineProfileAsync(profile);
        });
    }

    public static String format(long tokens) {
        return NUMBER_FMT.format(Math.max(0L, tokens)) + " \u26C3";
    }
}

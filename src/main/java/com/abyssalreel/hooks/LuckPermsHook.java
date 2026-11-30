package com.abyssalreel.hooks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Safe LuckPerms integration with automatic fallback to Bukkit Permissible checks.
 */
public final class LuckPermsHook {

    private final boolean available;
    private final LuckPermsBridge bridge;

    public LuckPermsHook(Logger logger) {
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            RegisteredServiceProvider<LuckPerms> provider =
                    Bukkit.getServicesManager().getRegistration(LuckPerms.class);
            if (provider != null) {
                this.bridge = new LuckPermsBridge(provider.getProvider());
                this.available = true;
                logger.info("Hooked into LuckPerms API.");
                return;
            }
        }
        this.bridge = null;
        this.available = false;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean hasPermission(CommandSender sender, String node) {
        if (sender.hasPermission(node)) {
            return true;
        }
        if (available && sender instanceof Player player) {
            return bridge.checkUserPermission(player.getUniqueId(), node);
        }
        return false;
    }

    public Optional<String> getPrimaryGroup(Player player) {
        if (!available) {
            return Optional.empty();
        }
        return bridge.getPrimaryGroup(player.getUniqueId());
    }

    public Optional<String> getPrefix(Player player) {
        if (!available) {
            return Optional.empty();
        }
        return bridge.getPrefix(player.getUniqueId());
    }

    private static final class LuckPermsBridge {
        private final LuckPerms api;

        private LuckPermsBridge(LuckPerms api) {
            this.api = api;
        }

        private boolean checkUserPermission(UUID uuid, String node) {
            User user = api.getUserManager().getUser(uuid);
            if (user == null) {
                return false;
            }
            return user.getCachedData().getPermissionData().checkPermission(node).asBoolean();
        }

        private Optional<String> getPrimaryGroup(UUID uuid) {
            User user = api.getUserManager().getUser(uuid);
            return user == null ? Optional.empty() : Optional.ofNullable(user.getPrimaryGroup());
        }

        private Optional<String> getPrefix(UUID uuid) {
            User user = api.getUserManager().getUser(uuid);
            if (user == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(user.getCachedData().getMetaData().getPrefix());
        }
    }
}

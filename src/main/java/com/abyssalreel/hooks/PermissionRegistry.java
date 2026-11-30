package com.abyssalreel.hooks;

import org.bukkit.Bukkit;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

import java.util.Map;

/**
 * Registers all plugin permission nodes cleanly into Bukkit/LuckPerms at startup.
 */
public final class PermissionRegistry {

    private PermissionRegistry() {}

    public static void registerAll() {
        PluginManager pm = Bukkit.getPluginManager();

        registerIfAbsent(pm, new Permission(
                PermissionNodes.USE,
                "Allows using AbyssalReel fishing, shop, sell, journal, and bait features.",
                PermissionDefault.TRUE
        ));
        registerIfAbsent(pm, new Permission(
                PermissionNodes.ADMIN_SHOP,
                "Allows managing Fish Token Shop items, prices, stock, and limits.",
                PermissionDefault.OP
        ));
        registerIfAbsent(pm, new Permission(
                PermissionNodes.ADMIN_RARITY,
                "Allows live-editing rarity weights, rod tier gates, and fish stats.",
                PermissionDefault.OP
        ));
        registerIfAbsent(pm, new Permission(
                PermissionNodes.ADMIN_TOKEN,
                "Allows managing player Fish Token balances.",
                PermissionDefault.OP
        ));
        registerIfAbsent(pm, new Permission(
                PermissionNodes.ADMIN_GIVE,
                "Allows giving custom rods, baits, and fish items.",
                PermissionDefault.OP
        ));
        registerIfAbsent(pm, new Permission(
                PermissionNodes.ADMIN_DEBUG,
                "Allows spawning 3D Mythical boss previews and viewing internal diagnostics.",
                PermissionDefault.OP
        ));

        Map<String, Boolean> adminChildren = Map.of(
                PermissionNodes.ADMIN_SHOP, true,
                PermissionNodes.ADMIN_RARITY, true,
                PermissionNodes.ADMIN_TOKEN, true,
                PermissionNodes.ADMIN_GIVE, true,
                PermissionNodes.ADMIN_DEBUG, true
        );
        registerIfAbsent(pm, new Permission(
                PermissionNodes.ADMIN_ALL,
                "Full administrative access to AbyssalReel.",
                PermissionDefault.OP,
                adminChildren
        ));
    }

    private static void registerIfAbsent(PluginManager pm, Permission permission) {
        if (pm.getPermission(permission.getName()) == null) {
            pm.addPermission(permission);
        }
    }
}

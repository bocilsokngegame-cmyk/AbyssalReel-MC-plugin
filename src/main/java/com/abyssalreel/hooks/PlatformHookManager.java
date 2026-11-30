package com.abyssalreel.hooks;

import com.abyssalreel.core.PluginSettings;

import java.util.logging.Logger;

/**
 * Coordinates external ecosystem hooks (LuckPerms, Floodgate/Geyser, Permissions).
 */
public final class PlatformHookManager {

    private final LuckPermsHook luckPermsHook;
    private final FloodgateHook floodgateHook;

    public PlatformHookManager(Logger logger, PluginSettings settings) {
        PermissionRegistry.registerAll();
        this.luckPermsHook = new LuckPermsHook(logger);
        this.floodgateHook = new FloodgateHook(logger, settings.bedrockPrefixFallback());
    }

    public LuckPermsHook luckPerms() {
        return luckPermsHook;
    }

    public FloodgateHook floodgate() {
        return floodgateHook;
    }
}

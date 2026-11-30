package com.abyssalreel.hooks;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Safe Floodgate/Geyser detector for adapting HUD rendering and mobile touch controls.
 */
public final class FloodgateHook {

    private final boolean available;
    private final String prefixFallback;
    private final FloodgateBridge bridge;

    public FloodgateHook(Logger logger, String prefixFallback) {
        this.prefixFallback = prefixFallback == null ? "." : prefixFallback;
        if (Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
            this.bridge = new FloodgateBridge();
            this.available = true;
            logger.info("Hooked into Floodgate API for Geyser/Bedrock Mobile support.");
        } else {
            this.bridge = null;
            this.available = false;
        }
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isBedrockPlayer(Player player) {
        if (player == null) {
            return false;
        }
        if (available && bridge.isFloodgatePlayer(player.getUniqueId())) {
            return true;
        }
        return !prefixFallback.isEmpty() && player.getName().startsWith(prefixFallback);
    }

    public boolean isBedrockPlayer(UUID uuid) {
        if (available && bridge.isFloodgatePlayer(uuid)) {
            return true;
        }
        Player online = Bukkit.getPlayer(uuid);
        return online != null && !prefixFallback.isEmpty() && online.getName().startsWith(prefixFallback);
    }

    public boolean isTouchDevice(Player player) {
        if (player == null) {
            return false;
        }
        if (available) {
            String os = bridge.getDeviceOsName(player.getUniqueId());
            if (os != null) {
                String upper = os.toUpperCase(Locale.ROOT);
                return upper.contains("ANDROID") || upper.contains("IOS") || upper.contains("GOOGLE");
            }
        }
        return isBedrockPlayer(player);
    }

    public String getClientPlatformLabel(Player player) {
        if (!isBedrockPlayer(player)) {
            return "Java";
        }
        if (available) {
            String os = bridge.getDeviceOsName(player.getUniqueId());
            if (os != null && !os.isBlank()) {
                return "Bedrock (" + os + ")";
            }
        }
        return "Bedrock";
    }

    private static final class FloodgateBridge {
        private boolean isFloodgatePlayer(UUID uuid) {
            return FloodgateApi.getInstance().isFloodgatePlayer(uuid);
        }

        private String getDeviceOsName(UUID uuid) {
            FloodgatePlayer fp = FloodgateApi.getInstance().getPlayer(uuid);
            if (fp == null || fp.getDeviceOs() == null) {
                return null;
            }
            return fp.getDeviceOs().name();
        }
    }
}

package com.abyssalreel.fishing;

import com.abyssalreel.database.model.ControlMode;
import com.abyssalreel.database.model.PlayerProfile;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.hooks.FloodgateHook;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages per-player reeling input modes and real-time thrust/impulse state for PC & Bedrock Mobile.
 */
public final class PlayerControlManager {

    private static final long HOLD_WINDOW_MS = 230L; // ~4.6 ticks smooth cadence for Bedrock & Java interact hold

    private final PlayerRepository playerRepository;
    private final FloodgateHook floodgateHook;

    private final Map<UUID, Long> interactHoldUntilMs = new ConcurrentHashMap<>();
    private final Set<UUID> pendingImpulses = ConcurrentHashMap.newKeySet();

    public PlayerControlManager(PlayerRepository playerRepository, FloodgateHook floodgateHook) {
        this.playerRepository = playerRepository;
        this.floodgateHook = floodgateHook;
    }

    public ControlMode getControlMode(Player player) {
        return playerRepository.getCached(player.getUniqueId())
                .map(PlayerProfile::controlMode)
                .orElse(ControlMode.TAP_HOLD);
    }

    public ControlMode setControlMode(Player player, ControlMode mode) {
        playerRepository.getCached(player.getUniqueId()).ifPresent(profile -> profile.setControlMode(mode));
        return mode;
    }

    public ControlMode cycleControlMode(Player player) {
        ControlMode next = getControlMode(player).next();
        return setControlMode(player, next);
    }

    public boolean isBedrockOrTouch(Player player) {
        return floodgateHook.isBedrockPlayer(player) || floodgateHook.isTouchDevice(player);
    }

    public void recordInteractInput(Player player) {
        UUID uuid = player.getUniqueId();
        ControlMode mode = getControlMode(player);
        if (mode == ControlMode.TAP_HOLD) {
            interactHoldUntilMs.put(uuid, System.currentTimeMillis() + HOLD_WINDOW_MS);
        } else if (mode == ControlMode.TAP_IMPULSE) {
            pendingImpulses.add(uuid);
        }
    }

    public boolean isHoldThrustActive(Player player) {
        ControlMode mode = getControlMode(player);
        return switch (mode) {
            case TAP_HOLD -> {
                Long until = interactHoldUntilMs.get(player.getUniqueId());
                yield until != null && System.currentTimeMillis() <= until;
            }
            case SNEAK_HOLD -> player.isSneaking();
            case TAP_IMPULSE -> false;
        };
    }

    public boolean consumeImpulse(Player player) {
        return pendingImpulses.remove(player.getUniqueId());
    }

    public void clearInputState(UUID uuid) {
        interactHoldUntilMs.remove(uuid);
        pendingImpulses.remove(uuid);
    }
}

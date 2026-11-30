package com.abyssalreel.items.registry;

import com.abyssalreel.database.repository.OverrideRepository;
import com.abyssalreel.items.factory.PDCKeys;
import com.abyssalreel.items.model.RodEnchantType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.EnumMap;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.CompletableFuture;

/**
 * Manages the 5 optional Rod Enchantments, live DB toggle, PDC storage, and stat bonuses.
 */
public final class EnchantManager {

    public static final String ENCHANTS_ENABLED_KEY = "enchants_enabled";

    private final OverrideRepository overrides;

    public EnchantManager(OverrideRepository overrides) {
        this.overrides = overrides;
    }

    public boolean isEnchantsEnabled() {
        return overrides.getBooleanSetting(ENCHANTS_ENABLED_KEY, true);
    }

    public CompletableFuture<Void> setEnchantsEnabledAsync(boolean enabled) {
        return overrides.setSettingAsync(ENCHANTS_ENABLED_KEY, Boolean.toString(enabled));
    }

    public Map<RodEnchantType, Integer> readEnchants(ItemStack rodItem, PDCKeys keys) {
        Map<RodEnchantType, Integer> result = new EnumMap<>(RodEnchantType.class);
        if (rodItem == null || !rodItem.hasItemMeta()) {
            return result;
        }
        String raw = rodItem.getItemMeta().getPersistentDataContainer().get(keys.rodEnchants(), PersistentDataType.STRING);
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String entry : raw.split(",")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) {
                continue;
            }
            RodEnchantType type = RodEnchantType.fromString(parts[0]);
            if (type == null) {
                continue;
            }
            try {
                int level = Math.max(1, Math.min(type.maxLevel(), Integer.parseInt(parts[1])));
                result.put(type, level);
            } catch (NumberFormatException ignored) {
                // Skip malformed entry
            }
        }
        return result;
    }

    public void writeEnchants(ItemStack rodItem, PDCKeys keys, Map<RodEnchantType, Integer> enchants) {
        if (rodItem == null || !rodItem.hasItemMeta()) {
            return;
        }
        ItemMeta meta = rodItem.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (enchants == null || enchants.isEmpty()) {
            pdc.remove(keys.rodEnchants());
        } else {
            StringJoiner joiner = new StringJoiner(",");
            for (Map.Entry<RodEnchantType, Integer> e : enchants.entrySet()) {
                int clamped = Math.max(1, Math.min(e.getKey().maxLevel(), e.getValue()));
                joiner.add(e.getKey().name() + ":" + clamped);
            }
            pdc.set(keys.rodEnchants(), PersistentDataType.STRING, joiner.toString());
        }
        rodItem.setItemMeta(meta);
    }

    /**
     * Applies or upgrades an enchantment on a rod. Returns true if the rod changed.
     */
    public boolean applyEnchant(ItemStack rodItem, PDCKeys keys, RodEnchantType type, int bookLevel) {
        if (!isEnchantsEnabled() || rodItem == null || type == null || bookLevel <= 0) {
            return false;
        }
        Map<RodEnchantType, Integer> current = readEnchants(rodItem, keys);
        int existing = current.getOrDefault(type, 0);
        int target = Math.min(type.maxLevel(), bookLevel);
        if (existing == target && existing < type.maxLevel() && bookLevel == existing) {
            // Combining two identical books upgrades by +1 up to maxLevel
            target = Math.min(type.maxLevel(), existing + 1);
        } else if (target <= existing) {
            return false;
        }
        current.put(type, target);
        writeEnchants(rodItem, keys, current);
        return true;
    }

    public double getLureBonus(Map<RodEnchantType, Integer> enchants) {
        if (!isEnchantsEnabled()) {
            return 0.0;
        }
        int lvl = enchants.getOrDefault(RodEnchantType.HASTY, 0);
        return lvl * 10.0; // +10%, +20%, +30%
    }

    public double getResilienceBonus(Map<RodEnchantType, Integer> enchants) {
        if (!isEnchantsEnabled()) {
            return 0.0;
        }
        int lvl = enchants.getOrDefault(RodEnchantType.RESILIENT, 0);
        return switch (lvl) {
            case 1 -> 15.0;
            case 2 -> 25.0;
            case 3 -> 35.0;
            default -> 0.0;
        };
    }

    public double getSteadyPenaltyReduction(Map<RodEnchantType, Integer> enchants) {
        if (!isEnchantsEnabled()) {
            return 0.0;
        }
        int lvl = enchants.getOrDefault(RodEnchantType.STEADY, 0);
        return lvl * 0.10; // +10% / +20% reduction to Progress Speed penalty
    }

    public double getBlessedWeightMultiplier(Map<RodEnchantType, Integer> enchants) {
        if (!isEnchantsEnabled()) {
            return 1.0;
        }
        int lvl = enchants.getOrDefault(RodEnchantType.BLESSED, 0);
        return 1.0 + (lvl * 0.15); // 1.15x / 1.30x / 1.45x
    }

    public double getAbyssalLuckBonus(Map<RodEnchantType, Integer> enchants) {
        if (!isEnchantsEnabled()) {
            return 0.0;
        }
        int lvl = enchants.getOrDefault(RodEnchantType.ABYSSAL_LUCK, 0);
        return switch (lvl) {
            case 1 -> 10.0;
            case 2 -> 18.0;
            case 3 -> 25.0;
            default -> 0.0;
        };
    }
}

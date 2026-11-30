package com.abyssalreel.items.registry;

import com.abyssalreel.items.factory.PDCKeys;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.RarityTier;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of all 7 fishing baits plus PDC helpers to attach, inspect, and consume bait on rods.
 */
public final class BaitManager {

    private final Map<String, BaitModel> baits = new LinkedHashMap<>();

    public BaitManager() {
        registerAll();
    }

    private void registerAll() {
        register(new BaitModel("earthworm", "Earthworm", RarityTier.ORDINARY, 15L,
                0.0, 10.0, 0.0, 0.0, 0.0, 0.0, 0.0,
                Material.BROWN_DYE, "+10% Lure Speed"));
        register(new BaitModel("river_shrimp", "River Shrimp", RarityTier.ORDINARY, 35L,
                5.0, 0.0, 10.0, 0.0, 0.0, 0.0, 0.0,
                Material.PINK_DYE, "+5% Luck, +10% Resilience"));
        register(new BaitModel("glow_berry_paste", "Glow Berry Paste", RarityTier.NON_ORDINARY, 80L,
                15.0, 15.0, 0.0, 0.0, 0.0, 0.0, 0.0,
                Material.GLOW_BERRIES, "+15% Luck, +15% Lure Speed"));
        register(new BaitModel("silver_minnow", "Silver Minnow", RarityTier.RARE, 180L,
                25.0, 0.0, 0.0, 15.0, 10.0, 0.0, 0.0,
                Material.COD, "+25% Luck, +15% Control Bar, +10% Fish Weight"));
        register(new BaitModel("abyssal_squid", "Abyssal Squid", RarityTier.EPIC, 450L,
                45.0, 0.0, 25.0, 0.0, 0.0, 15.0, 0.0,
                Material.INK_SAC, "+45% Luck, +25% Resilience, +15% Progress Speed"));
        register(new BaitModel("golden_krill", "Golden Krill", RarityTier.LEGENDARY, 1_200L,
                75.0, 0.0, 35.0, 0.0, 5.0, 20.0, 0.0,
                Material.GOLD_NUGGET, "+75% Luck, +35% Resilience, reduces Progress Speed penalty"));
        register(new BaitModel("leviathan_heart_bait", "Leviathan Heart Bait", RarityTier.MYTHICAL, 3_500L,
                120.0, 0.0, 50.0, 0.0, 15.0, 25.0, 0.25,
                Material.HEART_OF_THE_SEA, "+120% Luck, +50% Resilience, +25% Mythical Boss chance (Legendary/Mythical Rods)"));
    }

    private void register(BaitModel bait) {
        baits.put(bait.id(), bait);
    }

    public Optional<BaitModel> getBait(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(baits.get(id.toLowerCase(Locale.ROOT)));
    }

    public Collection<BaitModel> getAllBaits() {
        return Collections.unmodifiableCollection(baits.values());
    }

    public Optional<AttachedBait> getAttachedBait(ItemStack rodItem, PDCKeys keys) {
        if (rodItem == null || !rodItem.hasItemMeta()) {
            return Optional.empty();
        }
        PersistentDataContainer pdc = rodItem.getItemMeta().getPersistentDataContainer();
        String baitId = pdc.get(keys.rodBaitId(), PersistentDataType.STRING);
        Integer amount = pdc.get(keys.rodBaitAmount(), PersistentDataType.INTEGER);
        if (baitId == null || amount == null || amount <= 0) {
            return Optional.empty();
        }
        return getBait(baitId).map(bait -> new AttachedBait(bait, amount));
    }

    /**
     * Attaches bait into the rod's PDC. If matching bait is already attached, stacks amount up to 999.
     */
    public boolean attachBait(ItemStack rodItem, PDCKeys keys, BaitModel bait, int amount) {
        if (rodItem == null || bait == null || amount <= 0 || !rodItem.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = rodItem.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String currentId = pdc.get(keys.rodBaitId(), PersistentDataType.STRING);
        int currentAmt = Optional.ofNullable(pdc.get(keys.rodBaitAmount(), PersistentDataType.INTEGER)).orElse(0);

        int newAmount = bait.id().equals(currentId) ? Math.min(999, currentAmt + amount) : Math.min(999, amount);
        pdc.set(keys.rodBaitId(), PersistentDataType.STRING, bait.id());
        pdc.set(keys.rodBaitAmount(), PersistentDataType.INTEGER, newAmount);
        rodItem.setItemMeta(meta);
        return true;
    }

    /**
     * Consumes 1 unit of bait from the rod's PDC on cast, returning the consumed BaitModel if any.
     */
    public Optional<BaitModel> consumeBaitOnRod(ItemStack rodItem, PDCKeys keys) {
        if (rodItem == null || !rodItem.hasItemMeta()) {
            return Optional.empty();
        }
        ItemMeta meta = rodItem.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String baitId = pdc.get(keys.rodBaitId(), PersistentDataType.STRING);
        Integer amount = pdc.get(keys.rodBaitAmount(), PersistentDataType.INTEGER);
        if (baitId == null || amount == null || amount <= 0) {
            return Optional.empty();
        }
        Optional<BaitModel> baitOpt = getBait(baitId);
        if (baitOpt.isEmpty()) {
            pdc.remove(keys.rodBaitId());
            pdc.remove(keys.rodBaitAmount());
            rodItem.setItemMeta(meta);
            return Optional.empty();
        }

        int remaining = amount - 1;
        if (remaining <= 0) {
            pdc.remove(keys.rodBaitId());
            pdc.remove(keys.rodBaitAmount());
        } else {
            pdc.set(keys.rodBaitAmount(), PersistentDataType.INTEGER, remaining);
        }
        rodItem.setItemMeta(meta);
        return baitOpt;
    }

    public record AttachedBait(BaitModel bait, int amount) {}
}

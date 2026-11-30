package com.abyssalreel.gui;

import com.abyssalreel.database.model.FishOverrideRecord;
import com.abyssalreel.database.model.RarityOverrideRecord;
import com.abyssalreel.database.model.ShopItemRecord;
import com.abyssalreel.database.repository.OverrideRepository;
import com.abyssalreel.database.repository.ShopRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.fishing.boss.MythicalBossManager;
import com.abyssalreel.fishing.boss.MythicalBossType;
import com.abyssalreel.hooks.PermissionNodes;
import com.abyssalreel.hooks.PlatformHookManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import com.abyssalreel.items.registry.RodManager;
import com.abyssalreel.shop.ShopItem;
import com.abyssalreel.shop.ShopManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interactive In-Game Admin Control Panel GUI (/fa menu) — zero manual JSON/YAML editing needed.
 */
public final class AdminMenuGui extends AbyssalGuiHolder {

    public enum View {
        HOME, RARITIES, FISH, SHOP, GIVE, BOSSES
    }

    private static final int PAGE_SIZE = 28;
    private static final DecimalFormat DEC_FMT = new DecimalFormat("0.###");

    private final Player player;
    private final GuiManager guiManager;
    private final PlatformHookManager hooks;
    private final OverrideRepository overrides;
    private final ShopRepository shopRepository;
    private final ShopManager shopManager;
    private final EnchantManager enchantManager;
    private final FishManager fishManager;
    private final RodManager rodManager;
    private final BaitManager baitManager;
    private final AbyssalItemFactory itemFactory;
    private final MythicalBossManager bossManager;

    private final View view;
    private final int page;
    private final Map<Integer, Object> slotActions = new HashMap<>();

    public AdminMenuGui(
            Player player,
            GuiManager guiManager,
            PlatformHookManager hooks,
            OverrideRepository overrides,
            ShopRepository shopRepository,
            ShopManager shopManager,
            EnchantManager enchantManager,
            FishManager fishManager,
            RodManager rodManager,
            BaitManager baitManager,
            AbyssalItemFactory itemFactory,
            MythicalBossManager bossManager,
            View view,
            int page
    ) {
        this.player = player;
        this.guiManager = guiManager;
        this.hooks = hooks;
        this.overrides = overrides;
        this.shopRepository = shopRepository;
        this.shopManager = shopManager;
        this.enchantManager = enchantManager;
        this.fishManager = fishManager;
        this.rodManager = rodManager;
        this.baitManager = baitManager;
        this.itemFactory = itemFactory;
        this.bossManager = bossManager;
        this.view = view;
        this.page = Math.max(0, page);
        Inventory inv = Bukkit.createInventory(this, 54,
                Component.text("AbyssalReel Admin: " + view.name(), NamedTextColor.DARK_RED, TextDecoration.BOLD));
        bindInventory(inv);
        populate();
    }

    private void populate() {
        Inventory inv = getInventory();
        inv.clear();
        slotActions.clear();
        GuiUtils.fillBorder(inv, Material.RED_STAINED_GLASS_PANE);

        switch (view) {
            case HOME -> populateHome(inv);
            case RARITIES -> populateRarities(inv);
            case FISH -> populateFish(inv);
            case SHOP -> populateShop(inv);
            case GIVE -> populateGive(inv);
            case BOSSES -> populateBosses(inv);
        }

        if (view != View.HOME) {
            inv.setItem(45, GuiUtils.button(Material.ARROW,
                    Component.text("Back to Admin Home", NamedTextColor.YELLOW, TextDecoration.BOLD), List.of()));
        } else {
            inv.setItem(45, GuiUtils.backButton());
        }
    }

    private void populateHome(Inventory inv) {
        boolean enchantsOn = enchantManager.isEnchantsEnabled();
        inv.setItem(11, GuiUtils.button(Material.CHEST,
                Component.text("Shop Editor", NamedTextColor.GOLD, TextDecoration.BOLD),
                List.of(Component.text("Toggle or restock shop items live", NamedTextColor.GRAY),
                        Component.text("Tip: /fa shop add <id> <price> <stock> <limit>", NamedTextColor.DARK_GRAY))));
        inv.setItem(13, GuiUtils.button(Material.NETHER_STAR,
                Component.text("Rarity & Tier Gate Editor", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD),
                List.of(Component.text("Live edit drop weights & min rod tier", NamedTextColor.GRAY))));
        inv.setItem(15, GuiUtils.button(Material.TROPICAL_FISH,
                Component.text("Fish Price & Difficulty Editor", NamedTextColor.AQUA, TextDecoration.BOLD),
                List.of(Component.text("Live edit fish token prices & speed debuffs", NamedTextColor.GRAY))));
        inv.setItem(29, GuiUtils.button(Material.FISHING_ROD,
                Component.text("Quick Rod & Bait Giver", NamedTextColor.GREEN, TextDecoration.BOLD),
                List.of(Component.text("Spawn any of the 26 Rods or 7 Baits", NamedTextColor.GRAY))));
        inv.setItem(31, GuiUtils.button(enchantsOn ? Material.ENCHANTED_BOOK : Material.BOOK,
                Component.text("Rod Enchantments: " + (enchantsOn ? "ENABLED" : "DISABLED"),
                        enchantsOn ? NamedTextColor.GREEN : NamedTextColor.RED, TextDecoration.BOLD),
                List.of(Component.text("Click to toggle optional Rod Enchantments", NamedTextColor.GRAY))));
        inv.setItem(33, GuiUtils.button(Material.DRAGON_HEAD,
                Component.text("3D Mythical Boss Previewer", NamedTextColor.RED, TextDecoration.BOLD),
                List.of(Component.text("Spawn 10s 3D boss preview in front of you", NamedTextColor.GRAY))));
    }

    private void populateRarities(Inventory inv) {
        int slot = 10;
        for (RarityTier rarity : RarityTier.values()) {
            double weight = fishManager.getEffectiveRarityWeight(rarity);
            RarityTier minRod = fishManager.getEffectiveMinRodTier(rarity);
            inv.setItem(slot, GuiUtils.button(
                    Material.PAPER,
                    Component.text(rarity.displayName(), rarity.color(), TextDecoration.BOLD),
                    List.of(
                            Component.text("Weight: " + DEC_FMT.format(weight), NamedTextColor.WHITE),
                            Component.text("Min Rod Tier: " + minRod.displayName(), minRod.color()),
                            Component.empty(),
                            Component.text("Left-Click: +20% weight", NamedTextColor.GREEN),
                            Component.text("Right-Click: -20% weight", NamedTextColor.RED),
                            Component.text("Shift-Click: Cycle Min Rod Tier", NamedTextColor.YELLOW)
                    )
            ));
            slotActions.put(slot, rarity);
            slot++;
            if (slot % 9 == 8) {
                slot += 2;
            }
        }
    }

    private void populateFish(Inventory inv) {
        List<FishModel> list = List.copyOf(fishManager.getAllFish());
        int totalPages = Math.max(1, (int) Math.ceil(list.size() / (double) PAGE_SIZE));
        int cur = Math.min(page, totalPages - 1);
        int start = cur * PAGE_SIZE;

        int slot = 10;
        for (int i = start; i < Math.min(list.size(), start + PAGE_SIZE); i++) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            FishModel fish = list.get(i);
            long price = fishManager.getEffectivePrice(fish);
            double debuff = fishManager.getEffectiveProgressDebuff(fish);
            double agility = fishManager.getEffectiveAgility(fish);
            inv.setItem(slot, GuiUtils.button(
                    fish.iconMaterial(),
                    Component.text(fish.displayName(), fish.rarity().color(), TextDecoration.BOLD),
                    List.of(
                            Component.text("Base Price: " + TokenManager.format(price), NamedTextColor.GOLD),
                            Component.text("Progress Mod: " + (int) Math.round(debuff * 100) + "%", NamedTextColor.RED),
                            Component.text("Agility: " + DEC_FMT.format(agility), NamedTextColor.AQUA),
                            Component.empty(),
                            Component.text("Left-Click: +25% Price", NamedTextColor.GREEN),
                            Component.text("Right-Click: -20% Price", NamedTextColor.RED),
                            Component.text("Shift-Click: Cycle Debuff Difficulty", NamedTextColor.YELLOW)
                    )
            ));
            slotActions.put(slot, fish);
            slot++;
        }
        addPagination(inv, cur, totalPages);
    }

    private void populateShop(Inventory inv) {
        List<ShopItemRecord> list = List.copyOf(shopRepository.getAllItems());
        int totalPages = Math.max(1, (int) Math.ceil(list.size() / (double) PAGE_SIZE));
        int cur = Math.min(page, totalPages - 1);
        int start = cur * PAGE_SIZE;

        int slot = 10;
        for (int i = start; i < Math.min(list.size(), start + PAGE_SIZE); i++) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            ShopItemRecord rec = list.get(i);
            ItemStack icon = new ShopItem(rec).resolveItemStack(itemFactory, rodManager, baitManager)
                    .orElse(new ItemStack(Material.BARRIER));
            inv.setItem(slot, GuiUtils.button(
                    icon.getType(),
                    Component.text(rec.shopId(), rec.enabled() ? NamedTextColor.GREEN : NamedTextColor.RED, TextDecoration.BOLD),
                    List.of(
                            Component.text("Type: " + rec.itemType(), NamedTextColor.GRAY),
                            Component.text("Price: " + TokenManager.format(rec.price()), NamedTextColor.GOLD),
                            Component.text("Stock: " + rec.globalStock() + " | Limit: " + rec.playerLimit(), NamedTextColor.AQUA),
                            Component.text("Status: " + (rec.enabled() ? "ENABLED" : "DISABLED"),
                                    rec.enabled() ? NamedTextColor.GREEN : NamedTextColor.RED),
                            Component.empty(),
                            Component.text("Left-Click: Toggle Enabled", NamedTextColor.YELLOW),
                            Component.text("Right-Click: +25% Price", NamedTextColor.GREEN),
                            Component.text("Shift-Click: Restock to Max", NamedTextColor.AQUA)
                    )
            ));
            slotActions.put(slot, rec);
            slot++;
        }
        addPagination(inv, cur, totalPages);
    }

    private void populateGive(Inventory inv) {
        List<Object> entries = new java.util.ArrayList<>();
        entries.addAll(rodManager.getAllRods());
        entries.addAll(baitManager.getAllBaits());

        int totalPages = Math.max(1, (int) Math.ceil(entries.size() / (double) PAGE_SIZE));
        int cur = Math.min(page, totalPages - 1);
        int start = cur * PAGE_SIZE;

        int slot = 10;
        for (int i = start; i < Math.min(entries.size(), start + PAGE_SIZE); i++) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            Object obj = entries.get(i);
            if (obj instanceof RodModel rod) {
                inv.setItem(slot, itemFactory.createRod(rod));
            } else if (obj instanceof BaitModel bait) {
                inv.setItem(slot, itemFactory.createBait(bait, 10));
            }
            slotActions.put(slot, obj);
            slot++;
        }
        addPagination(inv, cur, totalPages);
    }

    private void populateBosses(Inventory inv) {
        int slot = 11;
        for (MythicalBossType boss : MythicalBossType.values()) {
            inv.setItem(slot, GuiUtils.button(
                    Material.DRAGON_HEAD,
                    Component.text(boss.displayName(), NamedTextColor.DARK_RED, TextDecoration.BOLD),
                    List.of(
                            Component.text("Click to spawn 10s 3D BlockDisplay preview", NamedTextColor.GRAY),
                            Component.text("Bounded <= 16x16x16 (1 Chunk), 0 Damage", NamedTextColor.AQUA)
                    )
            ));
            slotActions.put(slot, boss);
            slot++;
        }
    }

    private void addPagination(Inventory inv, int cur, int totalPages) {
        if (cur > 0) {
            inv.setItem(48, GuiUtils.button(Material.PAPER, Component.text("Previous Page", NamedTextColor.YELLOW), List.of()));
        }
        inv.setItem(49, GuiUtils.button(Material.COMPASS,
                Component.text("Page " + (cur + 1) + "/" + totalPages, NamedTextColor.AQUA), List.of()));
        if (cur < totalPages - 1) {
            inv.setItem(50, GuiUtils.button(Material.PAPER, Component.text("Next Page", NamedTextColor.YELLOW), List.of()));
        }
    }

    @Override
    public void onClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);

        if (raw == 45) {
            if (view == View.HOME) {
                guiManager.openMainMenu(player);
            } else {
                guiManager.openAdminMenu(player, View.HOME, 0);
            }
            return;
        }
        if (raw == 48 && page > 0 && isPageButton(event)) {
            guiManager.openAdminMenu(player, view, page - 1);
            return;
        }
        if (raw == 50 && isPageButton(event)) {
            guiManager.openAdminMenu(player, view, page + 1);
            return;
        }

        if (view == View.HOME) {
            switch (raw) {
                case 11 -> {
                    if (hasPerm(PermissionNodes.ADMIN_SHOP)) {
                        guiManager.openAdminMenu(player, View.SHOP, 0);
                    }
                }
                case 13 -> {
                    if (hasPerm(PermissionNodes.ADMIN_RARITY)) {
                        guiManager.openAdminMenu(player, View.RARITIES, 0);
                    }
                }
                case 15 -> {
                    if (hasPerm(PermissionNodes.ADMIN_RARITY)) {
                        guiManager.openAdminMenu(player, View.FISH, 0);
                    }
                }
                case 29 -> {
                    if (hasPerm(PermissionNodes.ADMIN_GIVE)) {
                        guiManager.openAdminMenu(player, View.GIVE, 0);
                    }
                }
                case 31 -> {
                    if (hasPerm(PermissionNodes.ADMIN_SHOP)) {
                        enchantManager.setEnchantsEnabledAsync(!enchantManager.isEnchantsEnabled())
                                .thenRun(() -> Bukkit.getScheduler().runTask(guiManager.plugin(), this::populate));
                    }
                }
                case 33 -> {
                    if (hasPerm(PermissionNodes.ADMIN_DEBUG)) {
                        guiManager.openAdminMenu(player, View.BOSSES, 0);
                    }
                }
                default -> { }
            }
            return;
        }

        Object actionObj = slotActions.get(raw);
        if (actionObj == null) {
            return;
        }

        if (actionObj instanceof RarityTier rarity && hasPerm(PermissionNodes.ADMIN_RARITY)) {
            double w = fishManager.getEffectiveRarityWeight(rarity);
            RarityTier minRod = fishManager.getEffectiveMinRodTier(rarity);
            if (event.isShiftClick()) {
                RarityTier[] tiers = RarityTier.values();
                int nextIdx = (minRod.ordinal() + 1) % 6; // Cap min rod tier within Ordinary..Mythical
                minRod = tiers[nextIdx];
            } else if (event.isRightClick()) {
                w = Math.max(0.001, Math.round((w * 0.80) * 1000.0) / 1000.0);
            } else {
                w = Math.round((w * 1.20) * 1000.0) / 1000.0;
            }
            overrides.saveRarityOverrideAsync(new RarityOverrideRecord(rarity.name(), w, minRod.name()));
            populate();
        } else if (actionObj instanceof FishModel fish && hasPerm(PermissionNodes.ADMIN_RARITY)) {
            long price = fishManager.getEffectivePrice(fish);
            double debuff = fishManager.getEffectiveProgressDebuff(fish);
            double agility = fishManager.getEffectiveAgility(fish);
            if (event.isShiftClick()) {
                debuff = debuff <= -0.85 ? 0.0 : Math.max(-0.90, Math.round((debuff - 0.15) * 100.0) / 100.0);
            } else if (event.isRightClick()) {
                price = Math.max(1L, Math.round(price * 0.80));
            } else {
                price = Math.max(1L, Math.round(price * 1.25));
            }
            overrides.saveFishOverrideAsync(new FishOverrideRecord(fish.id(), price, debuff, agility));
            populate();
        } else if (actionObj instanceof ShopItemRecord rec && hasPerm(PermissionNodes.ADMIN_SHOP)) {
            ShopItemRecord updated;
            if (event.isShiftClick()) {
                updated = new ShopItemRecord(rec.shopId(), rec.itemType(), rec.referenceId(), rec.serializedItemBase64(),
                        rec.price(), rec.maxGlobalStock(), rec.maxGlobalStock(), rec.playerLimit(),
                        rec.restockIntervalSeconds(), System.currentTimeMillis(), rec.enabled());
            } else if (event.isRightClick()) {
                updated = new ShopItemRecord(rec.shopId(), rec.itemType(), rec.referenceId(), rec.serializedItemBase64(),
                        Math.max(1L, Math.round(rec.price() * 1.25)), rec.globalStock(), rec.maxGlobalStock(), rec.playerLimit(),
                        rec.restockIntervalSeconds(), rec.lastRestockAt(), rec.enabled());
            } else {
                updated = new ShopItemRecord(rec.shopId(), rec.itemType(), rec.referenceId(), rec.serializedItemBase64(),
                        rec.price(), rec.globalStock(), rec.maxGlobalStock(), rec.playerLimit(),
                        rec.restockIntervalSeconds(), rec.lastRestockAt(), !rec.enabled());
            }
            shopRepository.upsertItemAsync(updated);
            populate();
        } else if (actionObj instanceof RodModel rod && hasPerm(PermissionNodes.ADMIN_GIVE)) {
            player.getInventory().addItem(itemFactory.createRod(rod));
            player.sendMessage(Component.text("Given " + rod.displayName(), NamedTextColor.GREEN));
        } else if (actionObj instanceof BaitModel bait && hasPerm(PermissionNodes.ADMIN_GIVE)) {
            player.getInventory().addItem(itemFactory.createBait(bait, 10));
            player.sendMessage(Component.text("Given 10x " + bait.displayName(), NamedTextColor.GREEN));
        } else if (actionObj instanceof MythicalBossType boss && hasPerm(PermissionNodes.ADMIN_DEBUG)) {
            player.closeInventory();
            bossManager.spawnPreview(player, boss.fishId());
            player.sendMessage(Component.text("Spawned 10s 3D preview of " + boss.displayName() + "!", NamedTextColor.GOLD));
        }
    }

    private static boolean isPageButton(InventoryClickEvent event) {
        return event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.PAPER;
    }

    private boolean hasPerm(String node) {
        if (hooks.luckPerms().hasPermission(player, node) || hooks.luckPerms().hasPermission(player, PermissionNodes.ADMIN_ALL)) {
            return true;
        }
        player.sendMessage(Component.text("Missing permission: " + node, NamedTextColor.RED));
        return false;
    }
}

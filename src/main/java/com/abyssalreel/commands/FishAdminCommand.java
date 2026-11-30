package com.abyssalreel.commands;

import com.abyssalreel.database.model.FishOverrideRecord;
import com.abyssalreel.database.model.RarityOverrideRecord;
import com.abyssalreel.database.model.ShopItemRecord;
import com.abyssalreel.database.repository.OverrideRepository;
import com.abyssalreel.database.repository.ShopRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.fishing.boss.MythicalBossManager;
import com.abyssalreel.fishing.boss.MythicalBossType;
import com.abyssalreel.gui.GuiManager;
import com.abyssalreel.hooks.PermissionNodes;
import com.abyssalreel.hooks.PlatformHookManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.model.BaitModel;
import com.abyssalreel.items.model.FishModel;
import com.abyssalreel.items.model.RarityTier;
import com.abyssalreel.items.model.RodEnchantType;
import com.abyssalreel.items.model.RodModel;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import com.abyssalreel.items.registry.RodManager;
import com.abyssalreel.shop.ShopManager;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Full in-game administrative command suite (/fishadmin, /fa) with live DB persistence and LuckPerms checks.
 */
public final class FishAdminCommand implements BasicCommand {

    private final PlatformHookManager hooks;
    private final GuiManager guiManager;
    private final ShopManager shopManager;
    private final ShopRepository shopRepository;
    private final OverrideRepository overrides;
    private final TokenManager tokenManager;
    private final RodManager rodManager;
    private final BaitManager baitManager;
    private final FishManager fishManager;
    private final EnchantManager enchantManager;
    private final AbyssalItemFactory itemFactory;
    private final MythicalBossManager bossManager;

    public FishAdminCommand(
            PlatformHookManager hooks,
            GuiManager guiManager,
            ShopManager shopManager,
            ShopRepository shopRepository,
            OverrideRepository overrides,
            TokenManager tokenManager,
            RodManager rodManager,
            BaitManager baitManager,
            FishManager fishManager,
            EnchantManager enchantManager,
            AbyssalItemFactory itemFactory,
            MythicalBossManager bossManager
    ) {
        this.hooks = hooks;
        this.guiManager = guiManager;
        this.shopManager = shopManager;
        this.shopRepository = shopRepository;
        this.overrides = overrides;
        this.tokenManager = tokenManager;
        this.rodManager = rodManager;
        this.baitManager = baitManager;
        this.fishManager = fishManager;
        this.enchantManager = enchantManager;
        this.itemFactory = itemFactory;
        this.bossManager = bossManager;
    }

    @Override
    public void execute(@NotNull CommandSourceStack source, @NotNull String[] args) {
        CommandSender sender = source.getSender();
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "menu" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Component.text("Only players can open the Admin GUI.", NamedTextColor.RED));
                    return;
                }
                if (!hasAnyAdminPerm(player)) {
                    deny(sender, PermissionNodes.ADMIN_ALL);
                    return;
                }
                guiManager.openAdminMenu(player);
            }
            case "shop" -> handleShop(sender, args);
            case "rarity" -> handleRarity(sender, args);
            case "fish" -> handleFish(sender, args);
            case "enchants" -> handleEnchants(sender, args);
            case "token", "tokens" -> handleToken(sender, args);
            case "give" -> handleGive(sender, args);
            case "spawnmythical" -> handleSpawnMythical(sender, args);
            default -> sendHelp(sender);
        }
    }

    private void handleShop(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_SHOP)) {
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /fa shop <add|edit|remove> ...", NamedTextColor.RED));
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Component.text("Hold the item in-game to run /fa shop add.", NamedTextColor.RED));
                    return;
                }
                if (args.length < 6) {
                    sender.sendMessage(Component.text("Usage: /fa shop add <id> <price> <globalStock|-1> <playerLimit|-1>", NamedTextColor.RED));
                    return;
                }
                ItemStack held = player.getInventory().getItemInMainHand();
                if (!shopManager.isValidHeldItem(held)) {
                    sender.sendMessage(Component.text("Hold an item in your main hand first!", NamedTextColor.RED));
                    return;
                }
                try {
                    String id = args[2];
                    long price = Long.parseLong(args[3]);
                    int stock = Integer.parseInt(args[4]);
                    int limit = Integer.parseInt(args[5]);
                    shopManager.addHeldItemAsync(id, held.clone(), price, stock, limit);
                    sender.sendMessage(Component.text("Added shop item '" + id + "' for " + TokenManager.format(price), NamedTextColor.GREEN));
                } catch (NumberFormatException ex) {
                    sender.sendMessage(Component.text("Price, stock, and limit must be integers.", NamedTextColor.RED));
                }
            }
            case "edit" -> {
                if (args.length < 5) {
                    sender.sendMessage(Component.text("Usage: /fa shop edit <id> <price|stock|limit|restock> <value>", NamedTextColor.RED));
                    return;
                }
                try {
                    long value = Long.parseLong(args[4]);
                    if (shopManager.editItemField(args[2], args[3], value)) {
                        sender.sendMessage(Component.text("Updated shop item '" + args[2] + "' (" + args[3] + " = " + value + ").", NamedTextColor.GREEN));
                    } else {
                        sender.sendMessage(Component.text("Unknown shop ID or field.", NamedTextColor.RED));
                    }
                } catch (NumberFormatException ex) {
                    sender.sendMessage(Component.text("Value must be an integer.", NamedTextColor.RED));
                }
            }
            case "remove" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /fa shop remove <id>", NamedTextColor.RED));
                    return;
                }
                shopManager.removeItemAsync(args[2]).thenAccept(removed ->
                        sender.sendMessage(Component.text(
                                removed ? "Removed shop item '" + args[2] + "'." : "Shop item not found.",
                                removed ? NamedTextColor.GREEN : NamedTextColor.RED
                        )));
            }
            default -> sender.sendMessage(Component.text("Usage: /fa shop <add|edit|remove> ...", NamedTextColor.RED));
        }
    }

    private void handleRarity(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_RARITY)) {
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(Component.text("Usage: /fa rarity <setchance|setminrod> <rarity> <value>", NamedTextColor.RED));
            return;
        }
        RarityTier rarity = RarityTier.fromString(args[2]);
        if (args[1].equalsIgnoreCase("setchance")) {
            try {
                double weight = Math.max(0.0, Double.parseDouble(args[3]));
                RarityTier minRod = fishManager.getEffectiveMinRodTier(rarity);
                overrides.saveRarityOverrideAsync(new RarityOverrideRecord(rarity.name(), weight, minRod.name()));
                sender.sendMessage(Component.text("Set rarity " + rarity.displayName() + " weight to " + weight, NamedTextColor.GREEN));
            } catch (NumberFormatException ex) {
                sender.sendMessage(Component.text("Weight must be a number.", NamedTextColor.RED));
            }
        } else if (args[1].equalsIgnoreCase("setminrod")) {
            RarityTier minRod = RarityTier.fromString(args[3]);
            double weight = fishManager.getEffectiveRarityWeight(rarity);
            overrides.saveRarityOverrideAsync(new RarityOverrideRecord(rarity.name(), weight, minRod.name()));
            sender.sendMessage(Component.text("Set rarity " + rarity.displayName() + " min rod tier to " + minRod.displayName(), NamedTextColor.GREEN));
        } else {
            sender.sendMessage(Component.text("Usage: /fa rarity <setchance|setminrod> <rarity> <value>", NamedTextColor.RED));
        }
    }

    private void handleFish(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_RARITY)) {
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(Component.text("Usage: /fa fish <setprice|setdifficulty> <fishId> ...", NamedTextColor.RED));
            return;
        }
        Optional<FishModel> fishOpt = fishManager.getFish(args[2]);
        if (fishOpt.isEmpty()) {
            sender.sendMessage(Component.text("Unknown fish ID: " + args[2], NamedTextColor.RED));
            return;
        }
        FishModel fish = fishOpt.get();
        if (args[1].equalsIgnoreCase("setprice")) {
            try {
                long price = Math.max(1L, Long.parseLong(args[3]));
                overrides.saveFishOverrideAsync(new FishOverrideRecord(
                        fish.id(),
                        price,
                        fishManager.getEffectiveProgressDebuff(fish),
                        fishManager.getEffectiveAgility(fish)
                ));
                sender.sendMessage(Component.text("Updated " + fish.displayName() + " price to " + TokenManager.format(price), NamedTextColor.GREEN));
            } catch (NumberFormatException ex) {
                sender.sendMessage(Component.text("Price must be an integer.", NamedTextColor.RED));
            }
        } else if (args[1].equalsIgnoreCase("setdifficulty")) {
            if (args.length < 5) {
                sender.sendMessage(Component.text("Usage: /fa fish setdifficulty <fishId> <progressDebuff> <agility>", NamedTextColor.RED));
                return;
            }
            try {
                double debuff = Math.max(-0.90, Math.min(0.50, Double.parseDouble(args[3])));
                double agility = Math.max(0.10, Math.min(1.00, Double.parseDouble(args[4])));
                overrides.saveFishOverrideAsync(new FishOverrideRecord(
                        fish.id(),
                        fishManager.getEffectivePrice(fish),
                        debuff,
                        agility
                ));
                sender.sendMessage(Component.text("Updated " + fish.displayName() + " difficulty (debuff=" + debuff + ", agility=" + agility + ")", NamedTextColor.GREEN));
            } catch (NumberFormatException ex) {
                sender.sendMessage(Component.text("Debuff and agility must be numbers (e.g. -0.65 0.80).", NamedTextColor.RED));
            }
        }
    }

    private void handleEnchants(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_SHOP)) {
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /fa enchants <enable|disable>", NamedTextColor.RED));
            return;
        }
        boolean enable = args[1].equalsIgnoreCase("enable") || args[1].equalsIgnoreCase("on");
        enchantManager.setEnchantsEnabledAsync(enable);
        sender.sendMessage(Component.text("Rod Enchantments are now " + (enable ? "ENABLED" : "DISABLED") + ".", NamedTextColor.GREEN));
    }

    private void handleToken(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_TOKEN)) {
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(Component.text("Usage: /fa token <give|take|set|check> <player> [amount]", NamedTextColor.RED));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        OfflinePlayer target = resolveOfflinePlayer(args[2]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[2], NamedTextColor.RED));
            return;
        }

        if (action.equals("check")) {
            tokenManager.getTokensAsync(target).thenAccept(opt ->
                    sender.sendMessage(Component.text(
                            (target.getName() != null ? target.getName() : args[2]) + " balance: "
                                    + TokenManager.format(opt.orElse(0L)),
                            NamedTextColor.GOLD
                    )));
            return;
        }

        if (args.length < 4) {
            sender.sendMessage(Component.text("Usage: /fa token " + action + " <player> <amount>", NamedTextColor.RED));
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(args[3]);
        } catch (NumberFormatException ex) {
            sender.sendMessage(Component.text("Amount must be an integer.", NamedTextColor.RED));
            return;
        }

        switch (action) {
            case "give" -> tokenManager.giveTokensAsync(target, amount).thenAccept(ok ->
                    sender.sendMessage(Component.text(ok ? "Gave " + TokenManager.format(amount) + " to " + args[2] : "Failed.",
                            ok ? NamedTextColor.GREEN : NamedTextColor.RED)));
            case "take" -> tokenManager.takeTokensAsync(target, amount).thenAccept(ok ->
                    sender.sendMessage(Component.text(ok ? "Took " + TokenManager.format(amount) + " from " + args[2] : "Insufficient balance or player missing.",
                            ok ? NamedTextColor.GREEN : NamedTextColor.RED)));
            case "set" -> tokenManager.setTokensAsync(target, amount).thenAccept(ok ->
                    sender.sendMessage(Component.text(ok ? "Set " + args[2] + "'s tokens to " + TokenManager.format(amount) : "Failed.",
                            ok ? NamedTextColor.GREEN : NamedTextColor.RED)));
            default -> sender.sendMessage(Component.text("Usage: /fa token <give|take|set|check> <player> [amount]", NamedTextColor.RED));
        }
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_GIVE)) {
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(Component.text("Usage: /fa give <rod|bait|enchant|fish> <player> <id> [amount]", NamedTextColor.RED));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Component.text("Target player must be online: " + args[2], NamedTextColor.RED));
            return;
        }
        int amount = 1;
        if (args.length >= 5) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[4])));
            } catch (NumberFormatException ignored) {
                amount = 1;
            }
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "rod" -> {
                Optional<RodModel> rod = rodManager.getRod(args[3]);
                if (rod.isEmpty()) {
                    sender.sendMessage(Component.text("Unknown rod ID: " + args[3], NamedTextColor.RED));
                    return;
                }
                for (int i = 0; i < amount; i++) {
                    target.getInventory().addItem(itemFactory.createRod(rod.get()));
                }
                sender.sendMessage(Component.text("Gave " + amount + "x " + rod.get().displayName() + " to " + target.getName(), NamedTextColor.GREEN));
            }
            case "bait" -> {
                Optional<BaitModel> bait = baitManager.getBait(args[3]);
                if (bait.isEmpty()) {
                    sender.sendMessage(Component.text("Unknown bait ID: " + args[3], NamedTextColor.RED));
                    return;
                }
                target.getInventory().addItem(itemFactory.createBait(bait.get(), amount));
                sender.sendMessage(Component.text("Gave " + amount + "x " + bait.get().displayName() + " to " + target.getName(), NamedTextColor.GREEN));
            }
            case "enchant" -> {
                RodEnchantType type = RodEnchantType.fromString(args[3]);
                if (type == null) {
                    sender.sendMessage(Component.text("Unknown enchant ID: " + args[3], NamedTextColor.RED));
                    return;
                }
                int level = Math.max(1, Math.min(type.maxLevel(), amount));
                target.getInventory().addItem(itemFactory.createEnchantBook(type, level));
                sender.sendMessage(Component.text("Gave " + type.displayName() + " " + type.toRoman(level) + " book to " + target.getName(), NamedTextColor.GREEN));
            }
            case "fish" -> {
                Optional<FishModel> fish = fishManager.getFish(args[3]);
                if (fish.isEmpty()) {
                    sender.sendMessage(Component.text("Unknown fish ID: " + args[3], NamedTextColor.RED));
                    return;
                }
                FishModel f = fish.get();
                long price = fishManager.getEffectivePrice(f);
                for (int i = 0; i < amount; i++) {
                    target.getInventory().addItem(itemFactory.createFish(f, f.minWeight(), price, target.getName()));
                }
                sender.sendMessage(Component.text("Gave " + amount + "x " + f.displayName() + " to " + target.getName(), NamedTextColor.GREEN));
            }
            default -> sender.sendMessage(Component.text("Usage: /fa give <rod|bait|enchant|fish> <player> <id> [amount]", NamedTextColor.RED));
        }
    }

    private void handleSpawnMythical(CommandSender sender, String[] args) {
        if (!checkPerm(sender, PermissionNodes.ADMIN_DEBUG)) {
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can preview 3D Mythical bosses.", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /fa spawnmythical <kraken|leviathan|megalodon|bloop|freezing_mammoth>", NamedTextColor.RED));
            return;
        }
        if (bossManager.spawnPreview(player, args[1])) {
            sender.sendMessage(Component.text("Spawned 10s 3D preview of '" + args[1] + "' in front of you (<= 1 Chunk, 0 Damage).", NamedTextColor.GOLD));
        } else {
            sender.sendMessage(Component.text("Unknown Mythical boss ID: " + args[1], NamedTextColor.RED));
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== AbyssalReel Admin (/fa) ===", NamedTextColor.RED, TextDecoration.BOLD));
        sender.sendMessage(Component.text("/fa menu", NamedTextColor.YELLOW).append(Component.text(" - Interactive Admin GUI", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/fa shop add <id> <price> <stock|-1> <limit|-1>", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa shop edit <id> <price|stock|limit|restock> <val>", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa shop remove <id>", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa rarity <setchance|setminrod> <rarity> <val>", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa fish <setprice|setdifficulty> <fishId> <vals>", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa enchants <enable|disable>", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa token <give|take|set|check> <player> [amount]", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa give <rod|bait|enchant|fish> <player> <id> [amt]", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/fa spawnmythical <bossId>", NamedTextColor.YELLOW));
    }

    private boolean checkPerm(CommandSender sender, String node) {
        if (hooks.luckPerms().hasPermission(sender, node) || hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_ALL)) {
            return true;
        }
        deny(sender, node);
        return false;
    }

    private boolean hasAnyAdminPerm(CommandSender sender) {
        return hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_ALL)
                || hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_SHOP)
                || hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_RARITY)
                || hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_TOKEN)
                || hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_GIVE)
                || hooks.luckPerms().hasPermission(sender, PermissionNodes.ADMIN_DEBUG);
    }

    private void deny(CommandSender sender, String node) {
        sender.sendMessage(Component.text("No permission (" + node + ").", NamedTextColor.RED));
    }

    private OfflinePlayer resolveOfflinePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        return online != null ? online : Bukkit.getOfflinePlayerIfCached(name);
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack source, @NotNull String[] args) {
        if (!hasAnyAdminPerm(source.getSender())) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(args[0], List.of("menu", "shop", "rarity", "fish", "enchants", "token", "give", "spawnmythical"));
        }
        String root = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            return switch (root) {
                case "shop" -> filter(args[1], List.of("add", "edit", "remove"));
                case "rarity" -> filter(args[1], List.of("setchance", "setminrod"));
                case "fish" -> filter(args[1], List.of("setprice", "setdifficulty"));
                case "enchants" -> filter(args[1], List.of("enable", "disable"));
                case "token", "tokens" -> filter(args[1], List.of("give", "take", "set", "check"));
                case "give" -> filter(args[1], List.of("rod", "bait", "enchant", "fish"));
                case "spawnmythical" -> filter(args[1], Arrays.stream(MythicalBossType.values()).map(MythicalBossType::fishId).toList());
                default -> List.of();
            };
        }
        if (args.length == 3) {
            return switch (root) {
                case "shop" -> (args[1].equalsIgnoreCase("edit") || args[1].equalsIgnoreCase("remove"))
                        ? filter(args[2], shopRepository.getAllItems().stream().map(ShopItemRecord::shopId).toList())
                        : List.of();
                case "rarity" -> filter(args[2], Arrays.stream(RarityTier.values()).map(r -> r.name().toLowerCase(Locale.ROOT)).toList());
                case "fish" -> filter(args[2], fishManager.getAllFish().stream().map(FishModel::id).toList());
                case "token", "tokens", "give" -> filter(args[2], Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
                default -> List.of();
            };
        }
        if (args.length == 4) {
            if (root.equals("shop") && args[1].equalsIgnoreCase("edit")) {
                return filter(args[3], List.of("price", "stock", "limit", "restock"));
            }
            if (root.equals("rarity") && args[1].equalsIgnoreCase("setminrod")) {
                return filter(args[3], List.of("ordinary", "unordinary", "rare", "epic", "legendary", "mythical"));
            }
            if (root.equals("give")) {
                return switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "rod" -> filter(args[3], rodManager.getAllRods().stream().map(RodModel::id).toList());
                    case "bait" -> filter(args[3], baitManager.getAllBaits().stream().map(BaitModel::id).toList());
                    case "enchant" -> filter(args[3], Arrays.stream(RodEnchantType.values()).map(e -> e.name().toLowerCase(Locale.ROOT)).toList());
                    case "fish" -> filter(args[3], fishManager.getAllFish().stream().map(FishModel::id).toList());
                    default -> List.of();
                };
            }
        }
        return List.of();
    }

    private static List<String> filter(String arg, List<String> options) {
        String lower = arg.toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}

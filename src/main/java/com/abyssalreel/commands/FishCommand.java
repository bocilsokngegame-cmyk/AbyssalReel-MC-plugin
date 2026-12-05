package com.abyssalreel.commands;

import com.abyssalreel.database.model.ControlMode;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.fishing.PlayerControlManager;
import com.abyssalreel.gui.GuiManager;
import com.abyssalreel.gui.SellGui;
import com.abyssalreel.hooks.PermissionNodes;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.registry.RodManager;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Player-facing /fish command opening GUIs, quick selling, and switching PC/Mobile controls.
 */
public final class FishCommand implements BasicCommand {

    private final PlayerControlManager controlManager;
    private final GuiManager guiManager;
    private final TokenManager tokenManager;
    private final AbyssalItemFactory itemFactory;
    private final RodManager rodManager;

    public FishCommand(
            PlayerControlManager controlManager,
            GuiManager guiManager,
            TokenManager tokenManager,
            AbyssalItemFactory itemFactory,
            RodManager rodManager
    ) {
        this.controlManager = controlManager;
        this.guiManager = guiManager;
        this.tokenManager = tokenManager;
        this.itemFactory = itemFactory;
        this.rodManager = rodManager;
    }

    @Override
    public void execute(@NotNull CommandSourceStack source, @NotNull String[] args) {
        CommandSender sender = source.getSender();
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("This command can only be used by players.", NamedTextColor.RED));
            return;
        }

        if (args.length == 0) {
            guiManager.openMainMenu(player);
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "menu" -> guiManager.openMainMenu(player);
            case "shop" -> guiManager.openShop(player, null, 0);
            case "sell" -> {
                if (args.length >= 2 && args[1].equalsIgnoreCase("all")) {
                    long earned = SellGui.sellAllInInventory(player, itemFactory, tokenManager);
                    if (earned > 0) {
                        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
                        player.sendMessage(Component.text("Sold all fish for ", NamedTextColor.GREEN)
                                .append(Component.text(TokenManager.format(earned), NamedTextColor.GOLD, TextDecoration.BOLD)));
                    } else {
                        player.sendMessage(Component.text("You have no caught AbyssalReel fish to sell.", NamedTextColor.GRAY));
                    }
                } else {
                    guiManager.openSell(player);
                }
            }
            case "journal", "bestiary" -> guiManager.openBestiary(player, 0);
            case "bait", "enchants" -> guiManager.openBait(player);
            case "controls", "control" -> handleControls(player, args);
            case "tokens", "token", "balance", "bal" -> {
                long tokens = tokenManager.getTokens(player.getUniqueId());
                player.sendMessage(Component.text("Fish Tokens: ", NamedTextColor.AQUA)
                        .append(Component.text(TokenManager.format(tokens), NamedTextColor.GOLD, TextDecoration.BOLD)));
            }
            case "starter" -> {
                if (hasAnyAbyssalRod(player)) {
                    player.sendMessage(Component.text("You already carry an AbyssalReel rod in your inventory!", NamedTextColor.RED));
                    return;
                }
                player.getInventory().addItem(itemFactory.createRod(rodManager.getStarterRod()));
                player.sendMessage(Component.text("Claimed Starter ", NamedTextColor.GREEN)
                        .append(Component.text("Wood Rod", NamedTextColor.GRAY, TextDecoration.BOLD)));
            }
            default -> sendHelp(player);
        }
    }

    private void handleControls(Player player, String[] args) {
        ControlMode updated;
        if (args.length >= 2) {
            String raw = args[1].toUpperCase(Locale.ROOT);
            if (!raw.equals("TAP_HOLD") && !raw.equals("HOLD_INTERACT")
                    && !raw.equals("SNEAK_HOLD") && !raw.equals("TAP_IMPULSE")) {
                player.sendMessage(Component.text("Invalid mode. Choose: tap_hold, sneak_hold, tap_impulse", NamedTextColor.RED));
                return;
            }
            updated = controlManager.setControlMode(player, ControlMode.fromString(raw));
        } else {
            updated = controlManager.cycleControlMode(player);
        }

        player.sendMessage(Component.text("Reeling Controls set to: ", NamedTextColor.AQUA)
                .append(Component.text(updated.displayName(), NamedTextColor.GOLD, TextDecoration.BOLD)));
    }

    private void sendHelp(Player player) {
        ControlMode current = controlManager.getControlMode(player);
        player.sendMessage(Component.text("=== AbyssalReel Commands ===", NamedTextColor.AQUA, TextDecoration.BOLD));
        player.sendMessage(Component.text("/fish", NamedTextColor.YELLOW).append(Component.text(" - Open main fishing menu", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish shop", NamedTextColor.YELLOW).append(Component.text(" - Open Fish Token Shop", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish sell [all]", NamedTextColor.YELLOW).append(Component.text(" - Sell caught fish", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish journal", NamedTextColor.YELLOW).append(Component.text(" - Open Bestiary", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish bait", NamedTextColor.YELLOW).append(Component.text(" - Attach Bait or Enchant Books", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish tokens", NamedTextColor.YELLOW).append(Component.text(" - Check Fish Token balance", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish starter", NamedTextColor.YELLOW).append(Component.text(" - Claim free Starter Wood Rod", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/fish controls [tap_hold|sneak_hold|tap_impulse]", NamedTextColor.YELLOW)
                .append(Component.text(" - Current: " + current.displayName(), NamedTextColor.GRAY)));
    }

    @Override
    public @Nullable String permission() {
        return PermissionNodes.USE;
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack source, @NotNull String[] args) {
        if (args.length == 1) {
            return filterPrefix(args[0], List.of("menu", "shop", "sell", "journal", "bait", "controls", "tokens", "starter"));
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("controls")) {
                return filterPrefix(args[1], List.of("tap_hold", "sneak_hold", "tap_impulse"));
            }
            if (args[0].equalsIgnoreCase("sell")) {
                return filterPrefix(args[1], List.of("all"));
            }
        }
        return List.of();
    }

    private boolean hasAnyAbyssalRod(Player player) {
        for (var stack : player.getInventory().getContents()) {
            if (itemFactory.isAbyssalRod(stack)) {
                return true;
            }
        }
        return itemFactory.isAbyssalRod(player.getInventory().getItemInOffHand());
    }

    private static List<String> filterPrefix(String arg, List<String> options) {
        String lower = arg.toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.startsWith(lower)).toList();
    }
}

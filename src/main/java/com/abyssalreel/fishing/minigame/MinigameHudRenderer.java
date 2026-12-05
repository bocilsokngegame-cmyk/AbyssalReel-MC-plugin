package com.abyssalreel.fishing.minigame;

import com.abyssalreel.fishing.PlayerControlManager;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

/**
 * Renders the 36-segment horizontal Stardew ActionBar and Fisch Progress BossBar.
 * Automatically switches between clean Java Unicode and Bedrock-safe high-contrast characters.
 */
public final class MinigameHudRenderer {

    public static final int TRACK_SEGMENTS = 36;

    private final PlayerControlManager controlManager;

    public MinigameHudRenderer(PlayerControlManager controlManager) {
        this.controlManager = controlManager;
    }

    public void render(MinigameSession session) {
        Player player = session.player();
        boolean bedrock = controlManager.isBedrockOrTouch(player);

        renderActionBar(session, player, bedrock);
        renderBossBar(session);
    }

    private void renderActionBar(MinigameSession session, Player player, boolean bedrock) {
        double barStart = session.barPos();
        double barEnd = barStart + session.barWidth();
        int fishSeg = toSegment(session.fishAI().fishPos());
        boolean inside = session.isFishInsideBar();
        boolean inked = session.disruptions().isInked();

        TextComponent.Builder builder = Component.text();
        builder.append(Component.text("[", NamedTextColor.DARK_GRAY));

        for (int i = 0; i < TRACK_SEGMENTS; i++) {
            double segCenter = ((i + 0.5) / TRACK_SEGMENTS) * 100.0;
            boolean inBar = segCenter >= barStart && segCenter <= barEnd;
            boolean isFish = !inked && i == fishSeg;
            HazardZone hazard = findHazardAt(session, i);

            if (isFish) {
                String glyph = bedrock ? ">" : "\u25C6"; // ◆ crisp BMP glyph in default Minecraft font
                NamedTextColor fishColor = inside ? NamedTextColor.GOLD : NamedTextColor.AQUA;
                builder.append(Component.text(glyph, fishColor, TextDecoration.BOLD));
            } else if (hazard != null && (hazard.isDetonated() || hazard.isFlashVisible())) {
                String warnGlyph = bedrock ? "!" : "\u26A0"; // ⚠
                NamedTextColor warnColor = hazard.isDetonated() ? NamedTextColor.DARK_PURPLE : NamedTextColor.RED;
                builder.append(Component.text(warnGlyph, warnColor, TextDecoration.BOLD));
            } else if (inBar) {
                String barGlyph = bedrock ? "=" : "\u2588"; // █
                NamedTextColor barColor = session.disruptions().isEdgeFrozen() && (i < 7 || i > TRACK_SEGMENTS - 8)
                        ? NamedTextColor.AQUA
                        : (inside ? NamedTextColor.GREEN : NamedTextColor.WHITE);
                builder.append(Component.text(barGlyph, barColor));
            } else {
                String emptyGlyph = bedrock ? "-" : "\u2591"; // ░
                builder.append(Component.text(emptyGlyph, NamedTextColor.DARK_GRAY));
            }
        }

        builder.append(Component.text("]", NamedTextColor.DARK_GRAY));
        player.sendActionBar(builder.build());
    }

    private void renderBossBar(MinigameSession session) {
        BossBar bar = session.bossBar();
        int pct = (int) Math.round(session.progress());
        int speedPct = (int) Math.round(session.effectiveProgressModifier() * 100.0);
        String speedLabel = (speedPct >= 0 ? "+" : "") + speedPct + "% Speed";

        TextComponent.Builder title = Component.text()
                .append(Component.text(session.rolledCatch().fish().displayName() + " ",
                        session.rolledCatch().fish().rarity().color()))
                .append(Component.text("| " + pct + "% ", NamedTextColor.WHITE))
                .append(Component.text("| " + speedLabel,
                        speedPct >= 0 ? NamedTextColor.GREEN : NamedTextColor.RED));

        BossDisruptionState d = session.disruptions();
        if (d.isInked()) {
            title.append(Component.text(" [INKED!]", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));
        }
        if (d.isAbyssalPull()) {
            title.append(Component.text(" [ABYSSAL PULL!]", NamedTextColor.BLUE, TextDecoration.BOLD));
        }
        if (d.isInvertedControl()) {
            title.append(Component.text(" [INVERTED!]", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        }
        if (d.isEdgeFrozen()) {
            title.append(Component.text(" [FROZEN EDGE!]", NamedTextColor.AQUA, TextDecoration.BOLD));
        }

        String statusTag = session.currentStatusTag();
        if (statusTag != null && !statusTag.isBlank()) {
            title.append(Component.text(" [" + statusTag + "]", NamedTextColor.GOLD));
        }

        bar.name(title.build());
        bar.progress((float) Math.max(0.0, Math.min(1.0, session.progress() / 100.0)));

        if (pct < 30) {
            bar.color(BossBar.Color.RED);
        } else if (pct < 70) {
            bar.color(BossBar.Color.YELLOW);
        } else {
            bar.color(BossBar.Color.GREEN);
        }
    }

    private HazardZone findHazardAt(MinigameSession session, int segmentIndex) {
        for (HazardZone zone : session.hazards()) {
            if (zone.containsSegment(segmentIndex, TRACK_SEGMENTS)) {
                return zone;
            }
        }
        return null;
    }

    private static int toSegment(double pos) {
        int seg = (int) Math.floor((pos / 100.0) * TRACK_SEGMENTS);
        return Math.max(0, Math.min(TRACK_SEGMENTS - 1, seg));
    }
}

package com.abyssalreel.fishing.boss;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Procedural multi-part BlockDisplay & ItemDisplay sea monster rig constrained strictly within 16x16x16 blocks.
 * Deals strictly 0 HP damage and cleans up every spawned entity deterministically.
 */
public final class MythicalBossRig {

    private static final float MAX_HALF_SPAN = 7.2f; // 14.4 blocks max width/depth (< 16x16x16 chunk cap)

    private final UUID ownerId;
    private final MythicalBossType type;
    private final Location anchorLocation;
    private final List<RigPart> parts = new ArrayList<>();
    private final boolean previewOnly;

    private int ageTicks;
    private int previewMaxTicks;
    private boolean despawned;

    public MythicalBossRig(UUID ownerId, MythicalBossType type, Location anchorLocation, boolean previewOnly) {
        this.ownerId = ownerId;
        this.type = type;
        this.anchorLocation = anchorLocation.clone();
        this.previewOnly = previewOnly;
        this.previewMaxTicks = previewOnly ? 200 : Integer.MAX_VALUE;
    }

    public UUID ownerId() { return ownerId; }
    public MythicalBossType type() { return type; }
    public Location anchorLocation() { return anchorLocation; }
    public int ageTicks() { return ageTicks; }
    public boolean isPreviewOnly() { return previewOnly; }
    public boolean isDespawned() { return despawned; }

    public void spawn() {
        World world = anchorLocation.getWorld();
        if (world == null) {
            return;
        }
        switch (type) {
            case KRAKEN -> buildKraken(world);
            case LEVIATHAN -> buildLeviathan(world);
            case MEGALODON -> buildMegalodon(world);
            case BLOOP -> buildBloop(world);
            case FREEZING_MAMMOTH -> buildFreezingMammoth(world);
        }
        world.spawnParticle(Particle.SPLASH, anchorLocation.clone().add(0, 0.5, 0), 45, 2.5, 1.0, 2.5, 0.2);
    }

    public boolean tick(Player viewer) {
        if (despawned || anchorLocation.getWorld() == null) {
            return false;
        }
        ageTicks += 2;
        if (previewOnly && ageTicks >= previewMaxTicks) {
            despawn();
            return false;
        }

        double emergeProgress = Math.min(1.0, ageTicks / 24.0);
        double emergeY = -4.0 + (4.2 * emergeProgress);
        double bobY = Math.sin(ageTicks * 0.14) * 0.35;

        float lookYaw = anchorLocation.getYaw();
        float lookPitch = 0.0f;
        if (viewer != null && viewer.isOnline() && viewer.getWorld().equals(anchorLocation.getWorld())) {
            Vector3f dir = new Vector3f(
                    (float) (viewer.getX() - anchorLocation.getX()),
                    (float) (viewer.getEyeLocation().getY() - (anchorLocation.getY() + 2.0)),
                    (float) (viewer.getZ() - anchorLocation.getZ())
            );
            if (dir.lengthSquared() > 0.01f) {
                lookYaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                double horiz = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
                lookPitch = (float) Math.max(-25.0, Math.min(25.0, -Math.toDegrees(Math.atan2(dir.y, horiz))));
            }
        }

        double yawRad = Math.toRadians(lookYaw);
        float cos = (float) Math.cos(yawRad);
        float sin = (float) Math.sin(yawRad);

        for (RigPart part : parts) {
            if (!part.entity.isValid()) {
                continue;
            }
            float animX = part.localOffset.x;
            float animY = part.localOffset.y + (float) (emergeY + bobY);
            float animZ = part.localOffset.z;
            float animAngle = 0.0f;

            switch (part.role) {
                case APPENDAGE -> {
                    float wave = (float) Math.sin(ageTicks * 0.20 + part.phaseOffset);
                    animY += wave * 0.75f;
                    animAngle = wave * 0.35f;
                }
                case JAW -> {
                    float snap = (float) Math.abs(Math.sin(ageTicks * 0.18 + part.phaseOffset));
                    animY -= snap * 0.65f;
                    animAngle = snap * 0.25f;
                }
                case FIN -> animAngle = (float) Math.sin(ageTicks * 0.22 + part.phaseOffset) * 0.28f;
                case HEAD, BODY -> { }
            }

            // Clamp tightly within 1 chunk (<= 16x16x16)
            animX = clamp(animX, -MAX_HALF_SPAN, MAX_HALF_SPAN);
            animZ = clamp(animZ, -MAX_HALF_SPAN, MAX_HALF_SPAN);
            animY = clamp(animY, -5.0f, 9.0f);

            float worldX = animX * cos - animZ * sin;
            float worldZ = animX * sin + animZ * cos;

            Location targetLoc = anchorLocation.clone().add(worldX, animY, worldZ);
            targetLoc.setYaw(lookYaw);
            targetLoc.setPitch(part.role == PartRole.HEAD ? lookPitch : 0.0f);

            part.entity.teleport(targetLoc);
            part.entity.setInterpolationDuration(3);
            part.entity.setInterpolationDelay(0);
            part.entity.setTransformation(new Transformation(
                    new Vector3f(-part.scale.x * 0.5f, -part.scale.y * 0.5f, -part.scale.z * 0.5f),
                    new AxisAngle4f(animAngle, 1.0f, 0.0f, 0.0f),
                    part.scale,
                    new AxisAngle4f()
            ));
        }

        if (ageTicks % 6 == 0) {
            spawnAmbientParticles();
        }
        return true;
    }

    private void spawnAmbientParticles() {
        World world = anchorLocation.getWorld();
        if (world == null) {
            return;
        }
        Location fx = anchorLocation.clone().add(0, 1.2, 0);
        switch (type) {
            case KRAKEN -> world.spawnParticle(Particle.SQUID_INK, fx, 14, 2.5, 1.0, 2.5, 0.05);
            case LEVIATHAN -> world.spawnParticle(Particle.BUBBLE_POP, fx, 20, 3.0, 1.2, 3.0, 0.08);
            case MEGALODON -> world.spawnParticle(Particle.SPLASH, fx, 25, 3.2, 0.8, 3.2, 0.15);
            case BLOOP -> world.spawnParticle(Particle.BUBBLE, fx, 24, 3.5, 1.5, 3.5, 0.10);
            case FREEZING_MAMMOTH -> world.spawnParticle(Particle.SNOWFLAKE, fx, 22, 3.0, 1.6, 3.0, 0.04);
        }
    }

    public void despawn() {
        if (despawned) {
            return;
        }
        despawned = true;
        if (anchorLocation.getWorld() != null) {
            anchorLocation.getWorld().spawnParticle(Particle.SPLASH, anchorLocation.clone().add(0, 0.6, 0), 30, 2.2, 0.8, 2.2, 0.18);
        }
        for (RigPart part : parts) {
            if (part.entity.isValid()) {
                part.entity.remove();
            }
        }
        parts.clear();
    }

    // --- Procedural Multi-Part Models (Each bounded <= 16x16x16) ---

    private void buildKraken(World w) {
        addBlock(w, Material.PURPLE_CONCRETE, new Vector3f(0, 3.2f, 0), new Vector3f(3.8f, 4.4f, 3.8f), PartRole.HEAD, 0);
        addBlock(w, Material.CRYING_OBSIDIAN, new Vector3f(0, 5.2f, -0.3f), new Vector3f(2.6f, 2.0f, 2.8f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.OCHRE_FROGLIGHT, new Vector3f(-1.2f, 3.1f, 1.85f), new Vector3f(0.8f, 0.7f, 0.5f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.OCHRE_FROGLIGHT, new Vector3f(1.2f, 3.1f, 1.85f), new Vector3f(0.8f, 0.7f, 0.5f), PartRole.HEAD, 0);

        for (int i = 0; i < 6; i++) {
            double angle = (Math.PI * 2.0 / 6.0) * i;
            float rx = (float) Math.cos(angle) * 4.0f;
            float rz = (float) Math.sin(angle) * 4.0f;
            addBlock(w, Material.PURPLE_TERRACOTTA, new Vector3f(rx, 1.2f, rz), new Vector3f(1.0f, 3.2f, 1.0f), PartRole.APPENDAGE, i * 0.9f);
            addBlock(w, Material.MAGENTA_GLAZED_TERRACOTTA, new Vector3f(rx * 1.35f, 2.6f, rz * 1.35f), new Vector3f(0.75f, 2.6f, 0.75f), PartRole.APPENDAGE, i * 0.9f + 0.6f);
        }
    }

    private void buildLeviathan(World w) {
        addBlock(w, Material.DARK_PRISMARINE, new Vector3f(0, 2.8f, 1.5f), new Vector3f(3.0f, 2.6f, 3.8f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(-1.1f, 3.1f, 3.1f), new Vector3f(0.6f, 0.6f, 0.6f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(1.1f, 3.1f, 3.1f), new Vector3f(0.6f, 0.6f, 0.6f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.AMETHYST_BLOCK, new Vector3f(-1.3f, 4.7f, 0.8f), new Vector3f(0.6f, 2.2f, 0.8f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.AMETHYST_BLOCK, new Vector3f(1.3f, 4.7f, 0.8f), new Vector3f(0.6f, 2.2f, 0.8f), PartRole.HEAD, 0);

        addBlock(w, Material.PRISMARINE_BRICKS, new Vector3f(0, 2.2f, -2.0f), new Vector3f(2.6f, 2.4f, 3.4f), PartRole.BODY, 0.3f);
        addBlock(w, Material.PRISMARINE, new Vector3f(0, 1.8f, -5.2f), new Vector3f(2.0f, 2.0f, 3.0f), PartRole.APPENDAGE, 1.1f);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(0, 4.0f, -2.2f), new Vector3f(0.5f, 1.8f, 2.8f), PartRole.FIN, 0.5f);
        addBlock(w, Material.PRISMARINE, new Vector3f(-2.6f, 2.4f, 0.2f), new Vector3f(2.4f, 0.4f, 1.6f), PartRole.FIN, 0.2f);
        addBlock(w, Material.PRISMARINE, new Vector3f(2.6f, 2.4f, 0.2f), new Vector3f(2.4f, 0.4f, 1.6f), PartRole.FIN, 1.4f);
    }

    private void buildMegalodon(World w) {
        addBlock(w, Material.GRAY_CONCRETE, new Vector3f(0, 2.4f, 0.5f), new Vector3f(3.8f, 3.0f, 5.5f), PartRole.HEAD, 0);
        addBlock(w, Material.DEEPSLATE, new Vector3f(0, 4.8f, -0.8f), new Vector3f(0.6f, 2.8f, 2.2f), PartRole.FIN, 0.2f);
        addBlock(w, Material.LIGHT_GRAY_CONCRETE, new Vector3f(0, 1.0f, 2.8f), new Vector3f(3.2f, 1.0f, 2.4f), PartRole.JAW, 0);
        addItem(w, Material.QUARTZ_BLOCK, new Vector3f(-1.0f, 1.6f, 3.7f), new Vector3f(0.45f, 0.9f, 0.45f), PartRole.JAW, 0);
        addItem(w, Material.QUARTZ_BLOCK, new Vector3f(0.0f, 1.6f, 3.8f), new Vector3f(0.45f, 1.0f, 0.45f), PartRole.JAW, 0);
        addItem(w, Material.QUARTZ_BLOCK, new Vector3f(1.0f, 1.6f, 3.7f), new Vector3f(0.45f, 0.9f, 0.45f), PartRole.JAW, 0);
        addBlock(w, Material.GRAY_CONCRETE, new Vector3f(0, 2.2f, -4.6f), new Vector3f(2.2f, 2.2f, 3.6f), PartRole.APPENDAGE, 0.8f);
    }

    private void buildBloop(World w) {
        addBlock(w, Material.BLACK_CONCRETE, new Vector3f(0, 2.8f, 0.0f), new Vector3f(5.2f, 4.4f, 5.2f), PartRole.HEAD, 0);
        addBlock(w, Material.SCULK, new Vector3f(0, 1.2f, 2.4f), new Vector3f(4.6f, 1.4f, 2.4f), PartRole.JAW, 0.4f);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(-2.0f, 3.6f, 2.4f), new Vector3f(0.75f, 0.75f, 0.5f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(2.0f, 3.6f, 2.4f), new Vector3f(0.75f, 0.75f, 0.5f), PartRole.HEAD, 0);
        addBlock(w, Material.SCULK, new Vector3f(-3.8f, 2.4f, -0.5f), new Vector3f(2.4f, 0.7f, 2.2f), PartRole.FIN, 0.5f);
        addBlock(w, Material.SCULK, new Vector3f(3.8f, 2.4f, -0.5f), new Vector3f(2.4f, 0.7f, 2.2f), PartRole.FIN, 1.5f);
    }

    private void buildFreezingMammoth(World w) {
        addBlock(w, Material.PACKED_ICE, new Vector3f(0, 3.0f, 0.0f), new Vector3f(4.4f, 4.0f, 5.0f), PartRole.BODY, 0);
        addBlock(w, Material.BLUE_ICE, new Vector3f(0, 4.6f, 1.8f), new Vector3f(3.2f, 2.8f, 2.8f), PartRole.HEAD, 0);
        addBlock(w, Material.BLUE_ICE, new Vector3f(0, 2.6f, 3.8f), new Vector3f(1.0f, 3.2f, 1.0f), PartRole.APPENDAGE, 0.3f);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(-1.2f, 4.8f, 3.1f), new Vector3f(0.6f, 0.6f, 0.4f), PartRole.HEAD, 0);
        addGlowingBlock(w, Material.SEA_LANTERN, new Vector3f(1.2f, 4.8f, 3.1f), new Vector3f(0.6f, 0.6f, 0.4f), PartRole.HEAD, 0);
        // Crystal tusks
        addBlock(w, Material.QUARTZ_BLOCK, new Vector3f(-1.8f, 2.8f, 4.2f), new Vector3f(0.7f, 0.7f, 3.2f), PartRole.HEAD, 0);
        addBlock(w, Material.QUARTZ_BLOCK, new Vector3f(1.8f, 2.8f, 4.2f), new Vector3f(0.7f, 0.7f, 3.2f), PartRole.HEAD, 0);
    }

    private void addBlock(World w, Material mat, Vector3f offset, Vector3f scale, PartRole role, float phase) {
        addBlockInternal(w, mat, offset, scale, role, phase, false);
    }

    private void addGlowingBlock(World w, Material mat, Vector3f offset, Vector3f scale, PartRole role, float phase) {
        addBlockInternal(w, mat, offset, scale, role, phase, true);
    }

    private void addBlockInternal(World w, Material mat, Vector3f offset, Vector3f scale, PartRole role, float phase, boolean bright) {
        BlockDisplay bd = w.spawn(anchorLocation, BlockDisplay.class, entity -> {
            entity.setBlock(mat.createBlockData());
            entity.setPersistent(false);
            entity.setGravity(false);
            entity.setInvulnerable(true);
            entity.setViewRange(1.0f);
            entity.setTeleportDuration(2);
            if (bright) {
                entity.setBrightness(new Display.Brightness(15, 15));
            }
        });
        parts.add(new RigPart(bd, offset, scale, role, phase));
    }

    private void addItem(World w, Material mat, Vector3f offset, Vector3f scale, PartRole role, float phase) {
        ItemDisplay id = w.spawn(anchorLocation, ItemDisplay.class, entity -> {
            entity.setItemStack(new ItemStack(mat));
            entity.setPersistent(false);
            entity.setGravity(false);
            entity.setInvulnerable(true);
            entity.setViewRange(1.0f);
            entity.setTeleportDuration(2);
        });
        parts.add(new RigPart(id, offset, scale, role, phase));
    }

    private static float clamp(float val, float min, float max) {
        return Math.max(min, Math.min(max, val));
    }

    private enum PartRole {
        HEAD, BODY, APPENDAGE, FIN, JAW
    }

    private record RigPart(
            Display entity,
            Vector3f localOffset,
            Vector3f scale,
            PartRole role,
            float phaseOffset
    ) {}
}

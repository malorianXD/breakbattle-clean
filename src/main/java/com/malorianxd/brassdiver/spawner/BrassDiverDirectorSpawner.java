package com.malorianxd.brassdiver.spawner;

import com.malorianxd.brassdiver.BrassDiverCommonConfig;
import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.entity.CorruptedBrassDiverEntity;
import com.malorianxd.brassdiver.registry.ModEntities;
import com.malorianxd.brassdiver.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Server-only, event-driven spawning; vanilla biome spawn lists are not used. */
@Mod.EventBusSubscriber(modid = BrassDiverMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BrassDiverDirectorSpawner {
    /** @deprecated Use BrassDiverCommonConfig for the live configured value. */
    @Deprecated
    public static final int MIN_SPAWN_INTERVAL_TICKS = BrassDiverCommonConfig.DEFAULT_MIN_SPAWN_INTERVAL_TICKS;
    /** @deprecated Use BrassDiverCommonConfig for the live configured value. */
    @Deprecated
    public static final int MAX_SPAWN_INTERVAL_TICKS = BrassDiverCommonConfig.DEFAULT_MAX_SPAWN_INTERVAL_TICKS;
    public static final double UNIQUE_RADIUS = 120.0D;
    public static final double MIN_SPAWN_DISTANCE = 25.0D;
    public static final double MAX_SPAWN_DISTANCE = 45.0D;
    public static final int REQUIRED_CLEARANCE_BLOCKS = 4;
    public static final double VIEW_DOT_LIMIT = 0.2D;
    /** @deprecated Use BrassDiverCommonConfig for the live configured value. */
    @Deprecated
    public static final float CORRUPTED_VARIANT_CHANCE =
            (float) BrassDiverCommonConfig.DEFAULT_CORRUPTED_VARIANT_CHANCE;

    private static final int SPAWN_ATTEMPTS = 32;
    private static final float HUNT_SOUND_VOLUME = 3.0F;
    private static final float HUNT_SOUND_PITCH = 0.42F;
    private static final Map<ServerLevel, Integer> COUNTDOWNS = new WeakHashMap<>();
    private static final Map<MinecraftServer, Integer> SERVER_COOLDOWNS = new WeakHashMap<>();

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        tickServerCooldown(event.getServer());
    }

    /** Advances the single server-wide gate, never once per dimension. */
    public static void tickServerCooldown(MinecraftServer server) {
        if (server == null) {
            return;
        }
        Integer remaining = SERVER_COOLDOWNS.get(server);
        if (remaining == null) {
            return;
        }
        if (remaining <= 1) {
            SERVER_COOLDOWNS.remove(server);
        } else {
            SERVER_COOLDOWNS.put(server, remaining - 1);
        }
    }

    public static int getServerSpawnCooldownTicks(ServerLevel level) {
        MinecraftServer server = level.getServer();
        Integer remaining = server == null ? null : SERVER_COOLDOWNS.get(server);
        return remaining == null ? 0 : remaining;
    }

    /** Test/command hook; normal production cooldowns expire through server ticks. */
    public static void clearServerSpawnCooldown(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (server != null) {
            SERVER_COOLDOWNS.remove(server);
        }
    }

    public static void startServerSpawnCooldown(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (server != null) {
            SERVER_COOLDOWNS.put(server, Math.max(BrassDiverCommonConfig.DEFAULT_SERVER_SPAWN_COOLDOWN_TICKS,
                    BrassDiverCommonConfig.serverSpawnCooldownTicks()));
        }
    }

    public static boolean isServerSpawnCooldownActive(ServerLevel level) {
        return getServerSpawnCooldownTicks(level) > 0;
    }

    /** Handles both the vanilla kill-credit callback and Forge's death event. */
    public static void onPlayerKill(BrassDiverEntity diver, Player player) {
        if (diver == null || player == null || diver.level.isClientSide || !(diver.level instanceof ServerLevel)) {
            return;
        }
        // Forge's death event and vanilla kill credit can report the same death.
        // A diver cannot make a distinct kill while retreating because all of
        // its harm paths are guarded, so its active retreat identifies the
        // duplicate callback. Another diver has independent state and can still
        // refresh the one server-wide cooldown for a genuine later kill.
        if (diver.isPostKillDespawning()) {
            return;
        }
        diver.beginPostKillDespawn(player);
        startServerSpawnCooldown((ServerLevel) diver.level);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Player) || victim.level.isClientSide) {
            return;
        }
        BrassDiverEntity diver = getKillingDiver(event.getSource());
        if (diver != null) {
            onPlayerKill(diver, (Player) victim);
        }
    }

    private static BrassDiverEntity getKillingDiver(DamageSource source) {
        if (source == null) {
            return null;
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof BrassDiverEntity) {
            return (BrassDiverEntity) attacker;
        }
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile) {
            Entity owner = ((Projectile) direct).getOwner();
            if (owner instanceof BrassDiverEntity) {
                return (BrassDiverEntity) owner;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER
                || !(event.level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        if (isServerSpawnCooldownActive(level)) {
            return;
        }

        Integer saved = COUNTDOWNS.get(level);
        int remaining = (saved == null ? nextSpawnDelay(level.random) : saved) - 1;
        if (remaining > 0) {
            COUNTDOWNS.put(level, remaining);
            return;
        }

        // A failed attempt also waits for a fresh configured interval. This
        // avoids turning an unsuitable location into an every-tick spawn loop.
        COUNTDOWNS.put(level, nextSpawnDelay(level.random));
        trySpawn(level, level.random);
    }

    public static int nextSpawnDelay(RandomSource random) {
        int min = Math.max(1, BrassDiverCommonConfig.minSpawnIntervalTicks());
        int max = Math.max(min, BrassDiverCommonConfig.maxSpawnIntervalTicks());
        return min + random.nextInt(max - min + 1);
    }

    /** Selects one real player in this dimension, then attempts one directed spawn. */
    public static boolean trySpawn(ServerLevel level, RandomSource random) {
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()) {
                candidates.add(player);
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        ServerPlayer player = candidates.get(random.nextInt(candidates.size()));
        return trySpawnForPlayer(level, player, random);
    }

    /** Visible for GameTests; production callers normally use the player-selecting overload. */
    public static boolean trySpawnForPlayer(ServerLevel level, Player player, RandomSource random) {
        if (!player.isAlive() || player.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL
                || isServerSpawnCooldownActive(level)) {
            return false;
        }
        // The local radius check is intentional even though the server-wide
        // loaded-entity check below is stronger: no director duplicate is ever
        // created near the selected player, and only one loaded hunt exists.
        if (hasLivingDiverWithin(level, player, UNIQUE_RADIUS) || hasLivingDiver(level)) {
            return false;
        }
        if (!shouldAttemptSpawn(level, random)) {
            return false;
        }

        BlockPos spawnPos = findSpawnPosition(level, player, random);
        if (spawnPos == null) {
            return false;
        }

        // Roll only after every weather, distance, view and clearance check has
        // succeeded.  The upper tail keeps a deterministic zero roll compatible
        // with the original forced-spawn GameTests while retaining exactly 15%.
        BrassDiverEntity diver = createDiver(level, random);
        diver.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        diver.setYRot(level.random.nextFloat() * 360.0F);
        diver.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                MobSpawnType.EVENT, null, null);
        // Director mobs use BrassDiverEntity's explicit idle/distance timer,
        // not an unconditional persistence flag that blocks future hunts.
        if (!level.addFreshEntity(diver)) {
            return false;
        }

        // A director spawn begins as an observation, not an immediate charge.
        // The old hunt sting is intentionally not played during silent stalking.
        diver.beginStalk(player);
        startServerSpawnCooldown(level);
        return true;
    }

    /** Creates the selected variant; no roll is made for failed spawn attempts. */
    public static BrassDiverEntity createDiver(ServerLevel level, RandomSource random) {
        return createDiver(level, random.nextFloat());
    }

    /** Deterministic entry point for spawn commands and boundary GameTests. */
    public static BrassDiverEntity createDiver(ServerLevel level, float roll) {
        if (isCorruptedVariantRoll(roll)) {
            return new CorruptedBrassDiverEntity(ModEntities.BROKEN_SPEAR.get(), level);
        }
        return new BrassDiverEntity(ModEntities.BRASS_DIVER.get(), level);
    }

    /** The upper configured tail of nextFloat()'s [0,1) range is Broken Spear. */
    public static boolean isCorruptedVariantRoll(float roll) {
        float chance = Mth.clamp(BrassDiverCommonConfig.corruptedVariantChance(), 0.0F, 1.0F);
        if (chance <= 0.0F) {
            return false;
        }
        if (chance >= 1.0F) {
            return true;
        }
        return roll >= 1.0F - chance;
    }

    /** Checks every loaded level so a second director hunt is not started elsewhere. */
    public static boolean hasLivingDiver(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return false;
        }
        for (ServerLevel other : server.getAllLevels()) {
            for (Entity entity : other.getAllEntities()) {
                if (entity instanceof BrassDiverEntity && entity.isAlive()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean hasLivingDiverWithin(ServerLevel level, Player player, double radius) {
        double radiusSqr = radius * radius;
        return !level.getEntitiesOfClass(
                BrassDiverEntity.class,
                player.getBoundingBox().inflate(radius),
                diver -> diver.isAlive() && diver.distanceToSqr(player) <= radiusSqr
        ).isEmpty();
    }

    public static float spawnChance(boolean night, boolean raining, boolean thundering) {
        return BrassDiverCommonConfig.spawnChance(night, raining, thundering);
    }

    private static boolean shouldAttemptSpawn(ServerLevel level, RandomSource random) {
        float chance = spawnChance(level.isNight(), level.isRaining(), level.isThundering());
        return random.nextFloat() < chance;
    }

    /**
     * Tries random surface columns in the 25–45 block annulus. Both the view
     * cone and a full four-block air column are mandatory for every candidate.
     */
    @Nullable
    public static BlockPos findSpawnPosition(ServerLevel level, Player player, RandomSource random) {
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = MIN_SPAWN_DISTANCE
                    + random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            BlockPos column = new BlockPos(x, 0, z);
            if (!level.hasChunkAt(column) || !level.getWorldBorder().isWithinBounds(column)) {
                continue;
            }

            // MOTION_BLOCKING includes leaves, so a tree canopy is considered
            // as a surface and rejected unless it is a genuinely sturdy floor.
            BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            if (isValidSpawnPosition(level, player, spawnPos)) {
                return spawnPos;
            }
        }
        return null;
    }

    public static boolean isValidSpawnPosition(ServerLevel level, Player player, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        double dx = center.x - player.getX();
        double dz = center.z - player.getZ();
        double horizontalDistanceSqr = dx * dx + dz * dz;
        if (horizontalDistanceSqr < MIN_SPAWN_DISTANCE * MIN_SPAWN_DISTANCE
                || horizontalDistanceSqr > MAX_SPAWN_DISTANCE * MAX_SPAWN_DISTANCE
                || !isOutsideView(player, center)) {
            return false;
        }
        return hasClearance(level, pos);
    }

    public static boolean isOutsideView(Player player, Vec3 spawnCenter) {
        Vec3 direction = spawnCenter.subtract(player.getEyePosition());
        if (direction.lengthSqr() < 1.0E-8D) {
            return false;
        }
        return player.getViewVector(1.0F).dot(direction.normalize()) < VIEW_DOT_LIMIT;
    }

    public static boolean hasClearance(ServerLevel level, BlockPos pos) {
        if (pos.getY() <= level.getMinBuildHeight()
                || pos.getY() + REQUIRED_CLEARANCE_BLOCKS > level.getMaxBuildHeight()
                || !level.hasChunkAt(pos)
                || !level.getWorldBorder().isWithinBounds(pos)) {
            return false;
        }

        BlockPos groundPos = pos.below();
        BlockState ground = level.getBlockState(groundPos);
        if (!ground.isFaceSturdy(level, groundPos, Direction.UP) || !ground.getFluidState().isEmpty()) {
            return false;
        }
        for (int i = 0; i < REQUIRED_CLEARANCE_BLOCKS; i++) {
            BlockPos clearancePos = pos.above(i);
            BlockState state = level.getBlockState(clearancePos);
            if (!state.isAir() || !state.getFluidState().isEmpty()) {
                return false;
            }
        }

        double halfWidth = ModEntities.BRASS_DIVER_WIDTH * 0.5D;
        AABB diverBox = new AABB(
                pos.getX() + 0.5D - halfWidth, pos.getY(), pos.getZ() + 0.5D - halfWidth,
                pos.getX() + 0.5D + halfWidth, pos.getY() + ModEntities.BRASS_DIVER_HEIGHT,
                pos.getZ() + 0.5D + halfWidth
        );
        return level.noCollision(diverBox) && !level.containsAnyLiquid(diverBox);
    }

    private static void playHuntSound(ServerLevel level, Player player, BlockPos spawnPos) {
        double x = spawnPos.getX() + 0.5D;
        double y = spawnPos.getY() + 1.5D;
        double z = spawnPos.getZ() + 0.5D;
        if (player instanceof ServerPlayer) {
            // Send only to the selected player, positioned at the distant spawn
            // rather than at the player's own head. Volume 3 remains audible at
            // 45 blocks while the low pitch keeps it muffled and remote.
            ((ServerPlayer) player).connection.send(new ClientboundSoundPacket(
                    ModSounds.AMBIENT.get(), SoundSource.HOSTILE,
                    x, y, z, HUNT_SOUND_VOLUME, HUNT_SOUND_PITCH, level.random.nextLong()
            ));
        } else {
            // GameTest mock players have no network connection.
            level.playSound(null, spawnPos, ModSounds.AMBIENT.get(), SoundSource.HOSTILE,
                    HUNT_SOUND_VOLUME, HUNT_SOUND_PITCH);
        }
    }

    private BrassDiverDirectorSpawner() {
    }
}

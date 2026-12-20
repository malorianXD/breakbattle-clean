package com.malorianxd.breakbattle.battle;

import com.malorianxd.breakbattle.BattleNetwork;
import com.malorianxd.breakbattle.registry.ModSounds;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Server-authoritative, short-lived rhythm battle. Four 15 second turns form two rounds. */
public final class BattleSession {
    private static final Set<BattleSession> ACTIVE = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Map<UUID, BattleSession> BY_ENTITY = new ConcurrentHashMap<>();
    private static final int TURN_TICKS = 15 * 20;
    private static final int BPM_TICKS = 12; // 100 BPM at 20 game ticks per second.
    private static final Random RANDOM = new Random();

    private final LivingEntity first, second;
    private final ServerLevel level;
    private final Vec3 firstPosition, secondPosition;
    private final float firstYaw, secondYaw;
    private final int[] scores = new int[2], poses = new int[2];
    private int turn, elapsed, lastProcessedBeat = -1, syncCounter;
    private boolean finished;

    private BattleSession(ServerPlayer starter, LivingEntity target) {
        first = starter; second = target; level = (ServerLevel) starter.level;
        Vec3 center = starter.position();
        Vec3 forward = Vec3.directionFromRotation(0, starter.getYRot()).normalize();
        firstPosition = center.subtract(forward.scale(2));
        secondPosition = center.add(forward.scale(2));
        firstYaw = yawToward(firstPosition, secondPosition); secondYaw = yawToward(secondPosition, firstPosition);
        reposition(first, firstPosition, firstYaw); reposition(second, secondPosition, secondYaw);
    }

    public static boolean start(ServerPlayer starter, LivingEntity target) {
        if (!starter.isAlive() || !target.isAlive() || starter.level != target.level || !(target instanceof ServerPlayer || target instanceof Villager)) return false;
        if (BY_ENTITY.containsKey(starter.getUUID()) || BY_ENTITY.containsKey(target.getUUID())) return false;
        BattleSession session = new BattleSession(starter, target);
        ACTIVE.add(session); BY_ENTITY.put(starter.getUUID(), session); BY_ENTITY.put(target.getUUID(), session);
        session.playBeat(); session.sync(true);
        return true;
    }

    public static void tick(MinecraftServer server) {
        for (BattleSession session : new ArrayList<>(ACTIVE)) session.tickSession(server);
    }

    private void tickSession(MinecraftServer server) {
        if (finished) return;
        if (!first.isAlive() || !second.isAlive() || first.isRemoved() || second.isRemoved() || first.level != level || second.level != level) {
            finish(null); return;
        }
        hold(first, firstPosition, firstYaw); hold(second, secondPosition, secondYaw);
        elapsed++;
        int beat = elapsed / BPM_TICKS;
        if (elapsed % BPM_TICKS == 0) playBeat();
        if (elapsed % BPM_TICKS == 6 && beat > 0 && lastProcessedBeat < beat) {
            lastProcessedBeat = beat; // missed beat: no input was received.
            poses[turn % 2] = 0;
            LivingEntity active = turn % 2 == 0 ? first : second;
            if (active instanceof ServerPlayer player)
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.breakbattle.miss"), true);
        }
        if (turn % 2 == 1 && second instanceof Villager && elapsed % BPM_TICKS == 2 && beat > 0 && beat > lastProcessedBeat) {
            lastProcessedBeat = beat;
            if (RANDOM.nextFloat() < 0.78f) {
                scores[1] += 100;
                poses[1] = 1 + RANDOM.nextInt(3);
            } else poses[1] = 0;
        }
        if (turn % 2 == 0 && first instanceof Villager && elapsed % BPM_TICKS == 2 && beat > 0 && beat > lastProcessedBeat) {
            lastProcessedBeat = beat;
            if (RANDOM.nextFloat() < 0.78f) { scores[0] += 100; poses[0] = 1 + RANDOM.nextInt(3); } else poses[0] = 0;
        }
        if (++syncCounter >= 5) { syncCounter = 0; sync(true); }
        if (elapsed >= TURN_TICKS) {
            elapsed = 0; turn++; lastProcessedBeat = -1;
            if (turn >= 4) finish(scores[0] == scores[1] ? null : scores[0] > scores[1] ? first : second);
            else sync(true);
        }
    }

    public static void input(ServerPlayer player, int direction) {
        BattleSession session = BY_ENTITY.get(player.getUUID());
        if (session == null || session.finished || direction < 0 || direction > 3) return;
        int activeIndex = session.turn % 2;
        LivingEntity active = activeIndex == 0 ? session.first : session.second;
        if (active != player) return;
        int beat = Math.max(1, Math.round(session.elapsed / (float) BPM_TICKS));
        if (beat <= session.lastProcessedBeat) return;
        int nearest = beat * BPM_TICKS;
        int offset = Math.abs(session.elapsed - nearest);
        if (offset > 5) return;
        int expected = directionForBeat(beat);
        session.lastProcessedBeat = beat;
        if (direction == expected) {
            if (offset <= 2) {
                session.scores[activeIndex] += 300; session.poses[activeIndex] = 3;
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.breakbattle.perfect"), true);
            } else {
                session.scores[activeIndex] += 150; session.poses[activeIndex] = 1 + direction % 2;
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.breakbattle.good"), true);
            }
        } else {
            session.poses[activeIndex] = 0;
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.breakbattle.miss"), true);
        }
        session.sync(true);
    }

    private static int directionForBeat(int beat) { return Math.floorMod(beat * 7 + 3, 4); }
    private void playBeat() { level.playSound(null, first.blockPosition(), ModSounds.BATTLE_TRACK.get(), net.minecraft.sounds.SoundSource.RECORDS, 0.8f, 1.0f); }

    private void sync(boolean send) {
        if (!send) return;
        UUID a = first.getUUID(), b = second.getUUID();
        BattleNetwork.State packet = new BattleNetwork.State(true, a, b, turn % 2, elapsed, scores[0], scores[1], poses[0], poses[1]);
        if (first instanceof ServerPlayer player) BattleNetwork.sendState(player, packet);
        if (second instanceof ServerPlayer player) BattleNetwork.sendState(player, packet);
    }

    private void finish(LivingEntity winner) {
        if (finished) return;
        finished = true;
        if (winner != null && winner.isAlive()) {
            winner.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 20 * 60 * 5, 0));
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fireworkData = new CompoundTag();
            fireworkData.putByte("Flight", (byte) 1);
            ListTag explosions = new ListTag();
            CompoundTag burst = new CompoundTag();
            burst.putByte("Type", (byte) 1);
            burst.putIntArray("Colors", new int[]{0xFF2D95, 0x32D4FF, 0xFFD447});
            burst.putIntArray("FadeColors", new int[]{0xFFFFFF});
            explosions.add(burst);
            fireworkData.put("Explosions", explosions);
            rocket.getOrCreateTag().put("Fireworks", fireworkData);
            FireworkRocketEntity firework = new FireworkRocketEntity(level, winner.getX(), winner.getY(), winner.getZ(), rocket);
            level.addFreshEntity(firework);
            if (winner instanceof ServerPlayer player) player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.breakbattle.win"), true);
            LivingEntity loser = winner == first ? second : first;
            if (loser instanceof ServerPlayer player) player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.breakbattle.loss"), true);
        }
        BattleNetwork.State ended = new BattleNetwork.State(false, first.getUUID(), second.getUUID(), 0, 0, scores[0], scores[1], 0, 0);
        if (first instanceof ServerPlayer player) BattleNetwork.sendState(player, ended);
        if (second instanceof ServerPlayer player) BattleNetwork.sendState(player, ended);
        ACTIVE.remove(this); BY_ENTITY.remove(first.getUUID()); BY_ENTITY.remove(second.getUUID());
        first.setDeltaMovement(Vec3.ZERO); second.setDeltaMovement(Vec3.ZERO);
    }

    public static void onLogout(ServerPlayer player) {
        BattleSession session = BY_ENTITY.get(player.getUUID());
        if (session != null) session.finish(null);
    }

    private void hold(LivingEntity entity, Vec3 position, float yaw) {
        if (entity instanceof Villager villager) villager.getNavigation().stop();
        reposition(entity, position, yaw);
    }
    private static void reposition(LivingEntity entity, Vec3 position, float yaw) {
        entity.teleportTo(position.x, position.y, position.z);
        entity.setYRot(yaw); entity.setYHeadRot(yaw); entity.setYBodyRot(yaw);
        entity.setDeltaMovement(Vec3.ZERO); entity.fallDistance = 0;
    }
    private static float yawToward(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
    }

    public static final class Events {
        @SubscribeEvent public void onLivingTick(LivingEvent.LivingTickEvent event) {
            BattleSession session = BY_ENTITY.get(event.getEntity().getUUID());
            if (session != null && !session.finished) {
                LivingEntity entity = event.getEntity();
                if (entity instanceof Villager villager) villager.getNavigation().stop();
                entity.setDeltaMovement(Vec3.ZERO);
            }
        }
    }
}

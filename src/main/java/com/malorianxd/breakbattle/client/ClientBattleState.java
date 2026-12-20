package com.malorianxd.breakbattle.client;

import com.malorianxd.breakbattle.BattleNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientBattleState {
    private static volatile BattleNetwork.State state = new BattleNetwork.State(false, null, null, 0, 0, 0, 0, 0, 0);
    private static final Map<UUID, Integer> TEST_POSES = new ConcurrentHashMap<>();
    private ClientBattleState() {}
    public static void accept(BattleNetwork.State next) { state = next; }
    public static BattleNetwork.State get() { return state; }
    public static void setTestPose(UUID id, int pose) { TEST_POSES.put(id, pose); }
    public static int poseFor(LivingEntity entity) {
        BattleNetwork.State current = state;
        if (current.running()) {
            if (entity.getUUID().equals(current.first())) return current.firstPose();
            if (entity.getUUID().equals(current.second())) return current.secondPose();
        }
        Integer test = TEST_POSES.get(entity.getUUID());
        return test == null ? -1 : test;
    }
    public static boolean isLocalActive() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !state.running()) return false;
        UUID active = state.activeIndex() == 0 ? state.first() : state.second();
        return mc.player.getUUID().equals(active);
    }
}

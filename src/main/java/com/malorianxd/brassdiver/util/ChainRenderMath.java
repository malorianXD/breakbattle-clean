package com.malorianxd.brassdiver.util;

import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Server-safe world-space math shared by the client chain renderer and GameTests.
 * No PoseStack or other client-only type is referenced from this class.
 */
public final class ChainRenderMath {
    private static final double START_FORWARD_OFFSET = 0.65D;
    private static final double START_RIGHT_OFFSET = 0.75D;
    private static final double START_HEIGHT = 2.05D;
    private static final double TARGET_CHEST_HEIGHT = 0.65D;

    private ChainRenderMath() {
    }

    public static Vec3 getDiverPosition(BrassDiverEntity diver, float partialTick) {
        double diverX = Mth.lerp(partialTick, diver.xo, diver.getX());
        double diverY = Mth.lerp(partialTick, diver.yo, diver.getY());
        double diverZ = Mth.lerp(partialTick, diver.zo, diver.getZ());
        return new Vec3(diverX, diverY, diverZ);
    }

    /** Returns the right-forearm spool position in unrotated world space. */
    public static Vec3 getStartWorld(BrassDiverEntity diver, float partialTick) {
        Vec3 diverPosition = getDiverPosition(diver, partialTick);
        float bodyRad = Mth.lerp(partialTick, diver.yBodyRotO, diver.yBodyRot) * Mth.DEG_TO_RAD;
        double forwardX = Math.sin(-bodyRad);
        double forwardZ = Math.cos(-bodyRad);
        double rightX = -Math.cos(-bodyRad);
        double rightZ = Math.sin(-bodyRad);
        return new Vec3(
                diverPosition.x + forwardX * START_FORWARD_OFFSET + rightX * START_RIGHT_OFFSET,
                diverPosition.y + START_HEIGHT,
                diverPosition.z + forwardZ * START_FORWARD_OFFSET + rightZ * START_RIGHT_OFFSET
        );
    }

    /** Returns the interpolated projectile position or a living target's chest. */
    public static Vec3 getEndWorld(Entity endpoint, float partialTick) {
        double targetX = Mth.lerp(partialTick, endpoint.xo, endpoint.getX());
        double targetY = Mth.lerp(partialTick, endpoint.yo, endpoint.getY());
        double targetZ = Mth.lerp(partialTick, endpoint.zo, endpoint.getZ());
        if (endpoint instanceof LivingEntity) {
            targetY += endpoint.getBbHeight() * TARGET_CHEST_HEIGHT;
        }
        return new Vec3(targetX, targetY, targetZ);
    }

    public static float getYaw(Vec3 vector) {
        return (float) Math.atan2(vector.x, vector.z);
    }

    public static float getPitch(Vec3 vector) {
        double horizontalDist = Math.sqrt(vector.x * vector.x + vector.z * vector.z);
        return (float) -Math.atan2(vector.y, horizontalDist);
    }
}

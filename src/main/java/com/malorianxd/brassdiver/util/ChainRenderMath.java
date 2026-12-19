package com.malorianxd.brassdiver.util;

import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
    private static final double PLAYER_START_FORWARD = 0.45D;
    private static final double PLAYER_START_RIGHT = 0.22D;
    private static final double PLAYER_START_DROP = 0.18D;

    private ChainRenderMath() {
    }

    public static Vec3 getEntityPosition(Entity entity, float partialTick) {
        double x = Mth.lerp(partialTick, entity.xo, entity.getX());
        double y = Mth.lerp(partialTick, entity.yo, entity.getY());
        double z = Mth.lerp(partialTick, entity.zo, entity.getZ());
        return new Vec3(x, y, z);
    }

    public static Vec3 getDiverPosition(BrassDiverEntity diver, float partialTick) {
        return getEntityPosition(diver, partialTick);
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

    /** Shared by the server spawn point and client renderer for the gun muzzle. */
    public static Vec3 getPlayerHarpoonStartWorld(Player player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 view = player.getViewVector(partialTick);
        Vec3 horizontal = new Vec3(view.x, 0.0D, view.z);
        if (horizontal.lengthSqr() < 1.0E-8D) {
            float yaw = player.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
            horizontal = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        } else {
            horizontal = horizontal.normalize();
        }
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        return eye.add(0.0D, -PLAYER_START_DROP, 0.0D)
                .add(view.scale(PLAYER_START_FORWARD))
                .add(right.scale(PLAYER_START_RIGHT));
    }

    /** Returns the interpolated projectile position or a living target's chest. */
    public static Vec3 getEndWorld(Entity endpoint, float partialTick) {
        Vec3 position = getEntityPosition(endpoint, partialTick);
        double targetY = position.y;
        if (endpoint instanceof LivingEntity) {
            targetY += endpoint.getBbHeight() * TARGET_CHEST_HEIGHT;
        }
        return new Vec3(position.x, targetY, position.z);
    }

    public static float getYaw(Vec3 vector) {
        return (float) Math.atan2(vector.x, vector.z);
    }

    public static float getPitch(Vec3 vector) {
        double horizontalDist = Math.sqrt(vector.x * vector.x + vector.z * vector.z);
        return (float) -Math.atan2(vector.y, horizontalDist);
    }
}

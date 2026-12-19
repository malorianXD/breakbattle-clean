package com.malorianxd.brassdiver.client;

import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only Forge arm pose for the player-operated harpoon gun. */
@OnlyIn(Dist.CLIENT)
public final class HarpoonGunClient {
    private static final String POSE_NAME = "brassdiver_harpoon_gun";

    /** Neutral ModelPart Euler angles; ModelPart applies Z, then Y, then X. */
    private static final float PRIMARY_X = radians(-69.923800F);
    private static final float PRIMARY_Y = radians(-33.160800F);
    private static final float PRIMARY_Z = radians(-2.967700F);

    private static final float SUPPORT_X = radians(-77.578501F);
    private static final float SUPPORT_Y = radians(35.829289F);
    private static final float SUPPORT_Z = radians(-0.354168F);
    private static final float SUPPORT_SLIM_X = radians(-77.718671F);
    private static final float SUPPORT_SLIM_Y = radians(30.661931F);
    private static final float SUPPORT_SLIM_Z = radians(-1.256456F);

    /**
     * Forge replaces the off-hand pose when a main-hand pose is two-handed.
     * The transformer therefore poses both arms itself when the off-hand is empty.
     */
    public static final HumanoidModel.ArmPose ARM_POSE = HumanoidModel.ArmPose.create(
            POSE_NAME, true, HarpoonGunClient::applyPose
    );

    public static HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return null;
        }
        // Other humanoids retain the ordinary one-handed item pose.
        return entity instanceof AbstractClientPlayer ? ARM_POSE : HumanoidModel.ArmPose.ITEM;
    }

    private static void applyPose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (!(entity instanceof AbstractClientPlayer) || arm != entity.getMainArm()) {
            return;
        }
        AbstractClientPlayer player = (AbstractClientPlayer) entity;

        // PlayerRenderer.renderHand reuses the player model for the local
        // first-person arm. Do not leak this third-person pose into that pass.
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == player && minecraft.options.getCameraType() == CameraType.FIRST_PERSON) {
            return;
        }

        boolean rightHanded = arm == HumanoidArm.RIGHT;
        boolean slim = "slim".equals(player.getModelName());
        Quaternion head = axisRotation(Vector3f.YP, model.head.yRot);
        head.mul(axisRotation(Vector3f.XP, model.head.xRot));

        if (rightHanded) {
            setRotation(model.rightArm, head, PRIMARY_X, PRIMARY_Y, PRIMARY_Z);
            if (player.getOffhandItem().isEmpty()) {
                setRotation(model.leftArm, head,
                        slim ? SUPPORT_SLIM_X : SUPPORT_X,
                        slim ? SUPPORT_SLIM_Y : SUPPORT_Y,
                        slim ? SUPPORT_SLIM_Z : SUPPORT_Z);
            }
        } else {
            // Mirror the neutral pose across the player's YZ plane. X rotation
            // is unchanged; Y and Z change sign for ModelPart's Z/Y/X order.
            setRotation(model.leftArm, head, PRIMARY_X, -PRIMARY_Y, -PRIMARY_Z);
            if (player.getOffhandItem().isEmpty()) {
                setRotation(model.rightArm, head,
                        slim ? SUPPORT_SLIM_X : SUPPORT_X,
                        slim ? -SUPPORT_SLIM_Y : -SUPPORT_Y,
                        slim ? -SUPPORT_SLIM_Z : -SUPPORT_Z);
            }
        }
    }

    private static void setRotation(ModelPart part, Quaternion head, float x, float y, float z) {
        Quaternion neutral = axisRotation(Vector3f.ZP, z);
        neutral.mul(axisRotation(Vector3f.YP, y));
        neutral.mul(axisRotation(Vector3f.XP, x));
        Quaternion combined = head.copy();
        combined.mul(neutral);

        // Extract Rz*Ry*Rx from basis columns. This is intentionally not
        // Quaternion.toXYZ(), which describes the item transform's Rx*Ry*Rz.
        Vector3f columnX = new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f columnY = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f columnZ = new Vector3f(0.0F, 0.0F, 1.0F);
        columnX.transform(combined);
        columnY.transform(combined);
        columnZ.transform(combined);

        float sinY = Mth.clamp(-columnX.z(), -1.0F, 1.0F);
        float yRot = (float) Math.asin(sinY);
        float xRot;
        float zRot;
        if (Math.abs(sinY) > 0.99999F) {
            // At gimbal lock choose Z=0. The sign of Y determines the
            // remaining X branch; using one fixed sign snaps at +90 degrees.
            zRot = 0.0F;
            xRot = (float) Math.atan2(columnY.x() * Math.signum(sinY), columnY.y());
        } else {
            xRot = (float) Math.atan2(columnY.z(), columnZ.z());
            zRot = (float) Math.atan2(columnX.y(), columnX.x());
        }
        part.setRotation(xRot, yRot, zRot);
    }

    private static Quaternion axisRotation(Vector3f axis, float angle) {
        return new Quaternion(axis, angle, false);
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private HarpoonGunClient() {
    }
}

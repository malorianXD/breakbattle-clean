package com.malorianxd.brassdiver.client.model;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.entity.CorruptedBrassDiverEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Corrupted-only hanging hose geometry and a heavy, asymmetric limping gait. */
public final class CorruptedBrassDiverModel extends BrassDiverModel<CorruptedBrassDiverEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(BrassDiverMod.MOD_ID, "broken_spear"), "main"
    );
    private static final int HOSE_SEGMENTS = 14;
    private static final float REST_LEG_ANGLE = -0.09F;
    private static final float REST_KNEE_ANGLE = 0.15F;

    private final List<ModelPart> hose = new ArrayList<>();
    private final List<Float> hoseBaseX = new ArrayList<>();
    private final List<Float> hoseBaseY = new ArrayList<>();
    private final List<Float> hoseBaseZ = new ArrayList<>();
    private final List<Float> hoseBasePosX = new ArrayList<>();
    private final List<Float> hoseBasePosY = new ArrayList<>();
    private final List<Float> hoseBasePosZ = new ArrayList<>();

    public CorruptedBrassDiverModel(ModelPart root) {
        super(root);
        for (int i = 0; i < HOSE_SEGMENTS; i++) {
            ModelPart segment = this.helmet.getChild("corrupted_hose_" + i);
            this.hose.add(segment);
            this.hoseBaseX.add(segment.xRot);
            this.hoseBaseY.add(segment.yRot);
            this.hoseBaseZ.add(segment.zRot);
            this.hoseBasePosX.add(segment.x);
            this.hoseBasePosY.add(segment.y);
            this.hoseBasePosZ.add(segment.z);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = createMesh();
        PartDefinition helmet = mesh.getRoot().getChild("body").getChild("helmet");

        // The mount sits on the upper-right backpack/helmet base. Model +Y is
        // down and +Z is behind, so every following point hangs lower along
        // the back instead of projecting horizontally from the head.
        helmet.addOrReplaceChild("corrupted_hose_mount", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-2.2F, -1.8F, -1.4F, 4.4F, 3.6F, 3.2F)
                        .texOffs(0, 192).addBox(-1.4F, -1.1F, 1.2F, 2.8F, 2.2F, 1.4F),
                PartPose.offset(hoseX(0.0F), hoseY(0.0F), hoseZ(0.0F)));

        for (int i = 0; i < HOSE_SEGMENTS; i++) {
            float t = i / (float) (HOSE_SEGMENTS - 1);
            float before = Math.max(0.0F, t - 1.0F / (HOSE_SEGMENTS - 1));
            float after = Math.min(1.0F, t + 1.0F / (HOSE_SEGMENTS - 1));
            float dx = hoseX(after) - hoseX(before);
            float dy = hoseY(after) - hoseY(before);
            float dz = hoseZ(after) - hoseZ(before);
            float yaw = (float) Math.atan2(dx, dz);
            float pitch = (float) -Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
            float roll = (i & 1) == 0 ? 0.08F : -0.08F;

            // Each corrugated section is aligned to the local tangent. The
            // overlapping cuffs form a continuous heavy cable, not a ladder.
            CubeListBuilder cube = CubeListBuilder.create()
                    .texOffs(0, i % 2 == 0 ? 64 : 192)
                    .addBox(-1.45F, -1.45F, -2.35F, 2.9F, 2.9F, 4.7F,
                            new CubeDeformation(i % 2 == 0 ? 0.24F : 0.0F));
            PartDefinition segment = helmet.addOrReplaceChild(
                    "corrupted_hose_" + i, cube,
                    PartPose.offsetAndRotation(hoseX(t), hoseY(t), hoseZ(t), pitch, yaw, roll)
            );
            if (i == HOSE_SEGMENTS - 1) {
                segment.addOrReplaceChild("torn_edge", CubeListBuilder.create()
                                .texOffs(0, 64).addBox(-1.35F, -1.25F, 1.8F, 0.9F, 1.1F, 2.0F)
                                .texOffs(0, 192).addBox(0.1F, -0.7F, 2.0F, 1.1F, 0.9F, 1.4F)
                                .texOffs(0, 64).addBox(-0.7F, 0.7F, 1.9F, 0.9F, 1.0F, 1.6F),
                        PartPose.offset(0.0F, 0.0F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static float hoseX(float t) {
        return 4.0F + 2.4F * Mth.sin(t * ((float) Math.PI * 0.85F));
    }

    private static float hoseY(float t) {
        // Strictly increasing Y: about 27 pixels of vertical drop. Together
        // with the rearward bow, the cable is roughly 1.8 blocks long.
        return 1.5F + 27.0F * t + 1.2F * Mth.sin(t * (float) Math.PI);
    }

    private static float hoseZ(float t) {
        return 10.0F + 5.5F * Mth.sin(t * ((float) Math.PI * 0.75F)) + 1.5F * t;
    }

    @Override
    public void setupAnim(CorruptedBrassDiverEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        float walk = entity.getWalkAmount(partialTick);
        float phase = entity.getWalkPhase(partialTick);
        float idle = Mth.sin(ageInTicks * 0.075F);
        float attackRootY = this.root.y;
        boolean slam = entity.getAttackType() == BrassDiverEntity.AttackType.OVERPRESSURE_SLAM;
        float ordinaryAttack = !slam && entity.getAttackType() != BrassDiverEntity.AttackType.NONE
                ? entity.getAttackWeight(ageInTicks) : 0.0F;
        float gaitWeight = 1.0F - Mth.clamp(ordinaryAttack, 0.0F, 1.0F);

        // A fixed sideways lean and a counter-tilted helmet remain visible at
        // rest. Ordinary attack poses can still briefly take over these bones.
        this.body.zRot = Mth.lerp(gaitWeight, this.body.zRot, 0.12F);
        this.helmet.zRot -= 0.08F * gaitWeight;

        // The left shoulder hangs near neutral instead of being rotated 90
        // degrees behind the body. Its swing trails the torso by 0.85 radians.
        float delayedStride = Mth.cos(phase - 0.85F);
        float leftArmPose = 0.05F + delayedStride * 0.30F * walk + idle * 0.025F;
        float leftElbowPose = -0.35F - Math.max(0.0F, delayedStride) * 0.16F * walk;
        this.leftArm.xRot = Mth.lerp(gaitWeight, this.leftArm.xRot, leftArmPose);
        this.leftArm.zRot = Mth.lerp(gaitWeight, this.leftArm.zRot, -0.12F);
        this.leftElbow.xRot = Mth.lerp(gaitWeight, this.leftElbow.xRot, leftElbowPose);

        // Independent leg curves create a real limp: the right leg has a wide
        // heavy stride, while the left has a short, delayed dragging step.
        float rightCycle = Mth.sin(phase);
        float leftCycle = Mth.sin(phase - 0.48F);
        float rightLift = Math.max(0.0F, rightCycle) * walk;
        float leftDrag = Math.max(0.0F, -leftCycle) * walk;
        float heavyStep = (float) Math.pow(Math.max(0.0F, rightCycle), 6.0F) * walk;

        float rightLegPose = REST_LEG_ANGLE - rightCycle * 0.88F * walk;
        float rightKneePose = REST_KNEE_ANGLE + rightLift * 0.92F + heavyStep * 0.18F;
        float rightFootPose = -(rightLegPose + rightKneePose) + rightLift * 0.24F;
        float leftLegPose = REST_LEG_ANGLE + leftCycle * 0.24F * walk;
        float leftKneePose = REST_KNEE_ANGLE + leftDrag * 0.30F;
        float leftFootPose = -(leftLegPose + leftKneePose) - leftDrag * 0.20F;

        this.rightLeg.xRot = Mth.lerp(gaitWeight, this.rightLeg.xRot, rightLegPose);
        this.rightKnee.xRot = Mth.lerp(gaitWeight, this.rightKnee.xRot, rightKneePose);
        this.rightFoot.xRot = Mth.lerp(gaitWeight, this.rightFoot.xRot, rightFootPose);
        this.leftLeg.xRot = Mth.lerp(gaitWeight, this.leftLeg.xRot, leftLegPose);
        this.leftKnee.xRot = Mth.lerp(gaitWeight, this.leftKnee.xRot, leftKneePose);
        this.leftFoot.xRot = Mth.lerp(gaitWeight, this.leftFoot.xRot, leftFootPose);
        this.rightLeg.zRot = Mth.lerp(gaitWeight, this.rightLeg.zRot, -rightLift * 0.10F);
        this.leftLeg.zRot = Mth.lerp(gaitWeight, this.leftLeg.zRot, leftDrag * 0.06F);

        // Recompute sole contact after replacing the base stride, then add a
        // positive model-Y crouch as weight transfers onto the dragging leg.
        float corruptedRootY = Math.min(
                groundOffset(this.leftLeg, this.leftKnee, this.leftFoot),
                groundOffset(this.rightLeg, this.rightKnee, this.rightFoot)
        );
        float weightTransfer = (float) Math.pow(
                Math.max(0.0F, Mth.sin(phase - 0.35F)), 4.0F) * walk;
        corruptedRootY += (0.45F + 1.55F * weightTransfer) * walk;
        this.root.y = Mth.lerp(gaitWeight, attackRootY, corruptedRootY);

        if (entity.isCorruptedTwitching()) {
            float direction = (entity.tickCount & 1) == 0 ? 1.0F : -1.0F;
            this.helmet.zRot += 0.32F * direction;
            this.rightArm.zRot += 0.28F * direction;
        }

        for (int i = 0; i < this.hose.size(); i++) {
            float t = i / (float) (HOSE_SEGMENTS - 1);
            ModelPart segment = this.hose.get(i);
            // The mount remains fixed; increasing sway toward the torn end
            // keeps the cable connected while it moves under its own weight.
            segment.x = this.hoseBasePosX.get(i) + Mth.sin(ageInTicks * 0.09F + i * 0.38F) * 0.12F * t;
            segment.y = this.hoseBasePosY.get(i) + Mth.cos(ageInTicks * 0.07F + i * 0.31F) * 0.06F * t;
            segment.z = this.hoseBasePosZ.get(i) + Mth.sin(ageInTicks * 0.08F + i * 0.27F) * 0.10F * t;
            segment.xRot = this.hoseBaseX.get(i) + Mth.sin(ageInTicks * 0.13F + i * 0.7F) * 0.035F;
            segment.yRot = this.hoseBaseY.get(i) + Mth.cos(ageInTicks * 0.09F + i * 0.4F) * 0.025F;
            segment.zRot = this.hoseBaseZ.get(i) + Mth.sin(ageInTicks * 0.17F + i * 0.5F) * 0.045F;
        }

        if (slam) {
            this.animateOverpressureSlam(entity, partialTick, ageInTicks);
        }
    }

    private void animateOverpressureSlam(CorruptedBrassDiverEntity entity,
                                         float partialTick, float ageInTicks) {
        CorruptedBrassDiverEntity.SlamPhase phase = entity.getSlamPhase();
        if (phase == CorruptedBrassDiverEntity.SlamPhase.WINDUP) {
            float t = Mth.clamp((entity.getAttackTick() + partialTick)
                    / (float) CorruptedBrassDiverEntity.SLAM_WINDUP_TICKS, 0.0F, 1.0F);
            float crouch = smooth(t);
            this.root.y += 2.1F * crouch;
            this.body.xRot += 0.34F * crouch;
            this.helmet.xRot += 0.18F * crouch;
            this.leftArm.xRot = lerp(this.leftArm.xRot, -0.42F, crouch);
            this.rightArm.xRot = lerp(this.rightArm.xRot, -0.42F, crouch);
            this.leftArm.zRot = lerp(this.leftArm.zRot, -0.82F, crouch);
            this.rightArm.zRot = lerp(this.rightArm.zRot, 0.82F, crouch);
            this.helmet.zRot += Mth.sin(ageInTicks * 2.4F) * 0.08F * crouch;
        } else if (phase == CorruptedBrassDiverEntity.SlamPhase.DASH) {
            this.root.y += 0.35F;
            this.body.xRot += 0.58F;
            this.helmet.xRot -= 0.20F;
            this.leftArm.xRot = 0.95F;
            this.rightArm.xRot = -1.10F;
            this.leftArm.zRot = -0.38F;
            this.rightArm.zRot = 0.38F;
        } else if (phase == CorruptedBrassDiverEntity.SlamPhase.SLAM) {
            float t = Mth.clamp((entity.getSlamTick() + partialTick)
                    / (float) CorruptedBrassDiverEntity.SLAM_RECOVERY_TICKS, 0.0F, 1.0F);
            float impact = 1.0F - smooth(Mth.clamp(t / 0.38F, 0.0F, 1.0F));
            float recover = smooth(t);
            this.root.y += 1.55F * impact;
            this.body.xRot += 0.72F * impact - 0.12F * recover;
            this.leftArm.xRot = lerp(this.leftArm.xRot, -1.42F, impact);
            this.rightArm.xRot = lerp(this.rightArm.xRot, -1.42F, impact);
            this.leftElbow.xRot = lerp(this.leftElbow.xRot, -0.82F, impact);
            this.rightElbow.xRot = lerp(this.rightElbow.xRot, -0.82F, impact);
            this.helmet.xRot += 0.24F * impact;
            this.helmet.zRot += Mth.sin(ageInTicks * 2.8F) * 0.12F * impact;
        }
    }

    private static float smooth(float value) {
        float x = Mth.clamp(value, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * Mth.clamp(amount, 0.0F, 1.0F);
    }
}

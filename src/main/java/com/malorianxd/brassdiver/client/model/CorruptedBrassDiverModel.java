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

/** Corrupted-only hose geometry and asymmetrical, intermittent animation. */
public final class CorruptedBrassDiverModel extends BrassDiverModel<CorruptedBrassDiverEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(BrassDiverMod.MOD_ID, "broken_spear"), "main"
    );
    private static final int HOSE_SEGMENTS = 14;

    private final List<ModelPart> hose = new ArrayList<>();
    private final List<Float> hoseBaseX = new ArrayList<>();
    private final List<Float> hoseBaseY = new ArrayList<>();
    private final List<Float> hoseBaseZ = new ArrayList<>();

    public CorruptedBrassDiverModel(ModelPart root) {
        super(root);
        for (int i = 0; i < HOSE_SEGMENTS; i++) {
            ModelPart segment = this.helmet.getChild("corrupted_hose_" + i);
            this.hose.add(segment);
            this.hoseBaseX.add(segment.xRot);
            this.hoseBaseY.add(segment.yRot);
            this.hoseBaseZ.add(segment.zRot);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = createMesh();
        PartDefinition helmet = mesh.getRoot().getChild("body").getChild("helmet");
        // The curve runs from the helmet/backpack toward +Z (behind the
        // model) and +X.  Its arc is about 28 pixels = 1.75 blocks long.
        for (int i = 0; i < HOSE_SEGMENTS; i++) {
            float t = i / (float) (HOSE_SEGMENTS - 1);
            float x = 7.0F + 7.0F * Mth.sin(t * ((float) Math.PI / 2.0F));
            float y = -7.0F + 3.0F * Mth.sin(t * ((float) Math.PI));
            float z = 6.0F + 26.0F * t;
            float yaw = 0.18F + t * 0.42F;
            float pitch = 0.10F * Mth.sin(t * ((float) Math.PI));
            float roll = 0.08F * Mth.cos(t * ((float) Math.PI) * 2.0F);
            CubeListBuilder cube = CubeListBuilder.create()
                    .texOffs(i % 2 == 0 ? 0 : 0, i % 2 == 0 ? 64 : 192)
                    .addBox(-1.8F, -1.8F, -2.5F, 3.6F, 3.6F, 5.0F,
                            new CubeDeformation(i % 2 == 0 ? 0.28F : 0.0F));
            PartDefinition segment = helmet.addOrReplaceChild(
                    "corrupted_hose_" + i, cube,
                    PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll)
            );
            if (i == HOSE_SEGMENTS - 1) {
                // Unequal teeth make the end read as torn rather than a capped
                // pipe.  They inherit the final segment's animated transform.
                segment.addOrReplaceChild("torn_edge", CubeListBuilder.create()
                                .texOffs(0, 64).addBox(-1.7F, -1.4F, 2.0F, 1.0F, 1.2F, 2.2F)
                                .texOffs(0, 192).addBox(0.1F, -0.8F, 2.2F, 1.2F, 1.0F, 1.5F)
                                .texOffs(0, 64).addBox(-0.8F, 0.8F, 2.1F, 1.0F, 1.1F, 1.8F),
                        PartPose.offset(0.0F, 0.0F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(CorruptedBrassDiverEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        float walk = entity.getWalkAmount(partialTick);
        float phase = entity.getWalkPhase(partialTick);
        float idle = Mth.sin(ageInTicks * 0.075F);

        // A permanent asymmetric lean, a trailing whip arm and a short sharp
        // right step are deliberately different from the ordinary gait.
        this.body.zRot = 0.11F;
        float delayedStride = Mth.cos(phase - 0.85F);
        this.leftArm.xRot = 0.78F + delayedStride * 0.16F * walk + idle * 0.025F;
        this.leftArm.zRot = -0.16F;
        this.leftElbow.xRot = 0.42F + Math.max(0.0F, delayedStride) * 0.12F * walk;

        float sharpStep = (float) Math.pow(Math.max(0.0F, Mth.sin(phase)), 10.0F) * walk;
        this.rightLeg.xRot += sharpStep * 0.38F;
        this.rightKnee.xRot += sharpStep * 0.52F;
        this.rightFoot.xRot = -(this.rightLeg.xRot + this.rightKnee.xRot) + sharpStep * 0.18F;
        // Model Y points down: this is a visible crouch on the sharp step.
        this.root.y += sharpStep * 0.85F;

        if (entity.isCorruptedTwitching()) {
            float direction = (entity.tickCount & 1) == 0 ? 1.0F : -1.0F;
            this.helmet.zRot += 0.32F * direction;
            this.rightArm.zRot += 0.28F * direction;
        }

        for (int i = 0; i < this.hose.size(); i++) {
            ModelPart segment = this.hose.get(i);
            segment.xRot = this.hoseBaseX.get(i) + Mth.sin(ageInTicks * 0.13F + i * 0.7F) * 0.035F;
            segment.yRot = this.hoseBaseY.get(i) + Mth.cos(ageInTicks * 0.09F + i * 0.4F) * 0.025F;
            segment.zRot = this.hoseBaseZ.get(i) + Mth.sin(ageInTicks * 0.17F + i * 0.5F) * 0.045F;
        }

        if (entity.getAttackType() == BrassDiverEntity.AttackType.OVERPRESSURE_SLAM) {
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

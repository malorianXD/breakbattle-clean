package com.malorianxd.brassdiver.client.model;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Hand-built, box-modelled diving suit. All dimensions are in model pixels;
 * the silhouette is 64 pixels tall (four blocks) including the top valve.
 * The front of the model is negative Z, as in vanilla entity models.
 */
public class BrassDiverModel extends EntityModel<BrassDiverEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(BrassDiverMod.MOD_ID, "brass_diver"), "main"
    );

    // Material regions in the 256x256 texture atlas. Each region is large
    // enough for the largest cube using it, so every face gets real texels.
    private static final int BRASS_U = 0;
    private static final int BRASS_V = 0;
    private static final int DARK_BRASS_U = 0;
    private static final int DARK_BRASS_V = 64;
    private static final int SUIT_U = 128;
    private static final int SUIT_V = 0;
    private static final int DARK_SUIT_U = 128;
    private static final int DARK_SUIT_V = 64;
    private static final int LEATHER_U = 0;
    private static final int LEATHER_V = 128;
    private static final int GLASS_U = 128;
    private static final int GLASS_V = 128;
    private static final int GLOW_U = 192;
    private static final int GLOW_V = 128;
    private static final int STEEL_U = 0;
    private static final int STEEL_V = 192;
    private static final float DEG_TO_RAD = (float) Math.PI / 180.0F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart helmet;
    private final ModelPart valve;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart harpoon;

    public BrassDiverModel(ModelPart root) {
        // EntityModel in 1.19.2 uses the no-arg constructor; the baked root
        // is kept explicitly (newer Minecraft versions changed this API).
        this.root = root;
        this.body = root.getChild("body");
        this.helmet = this.body.getChild("helmet");
        this.valve = this.helmet.getChild("valve");
        this.leftArm = this.body.getChild("left_arm");
        this.rightArm = this.body.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.harpoon = this.rightArm.getChild("harpoon");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(SUIT_U, SUIT_V).addBox(-10.0F, -20.0F, -6.0F, 20.0F, 20.0F, 12.0F)
                .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-8.5F, -18.0F, -7.0F, 17.0F, 12.0F, 1.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(-11.0F, -22.0F, -8.0F, 22.0F, 3.0F, 16.0F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-0.6F, -18.0F, -7.6F, 1.2F, 12.0F, 0.8F)
                .texOffs(LEATHER_U, LEATHER_V).addBox(-11.0F, -6.0F, -7.0F, 22.0F, 4.0F, 14.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(-3.0F, -6.2F, -8.0F, 6.0F, 4.4F, 1.2F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-1.0F, -5.2F, -8.8F, 2.0F, 2.0F, 0.8F)
                .texOffs(LEATHER_U, LEATHER_V).addBox(7.0F, -5.0F, -8.0F, 4.0F, 6.0F, 3.0F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-7.0F, -18.0F, 6.0F, 14.0F, 15.0F, 4.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(-6.0F, -17.0F, 10.0F, 4.0F, 13.0F, 3.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(2.0F, -17.0F, 10.0F, 4.0F, 13.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // A diagonal chest strap and its buckle are separate geometry, not a
        // painted-on humanoid texture.
        body.addOrReplaceChild("chest_strap", CubeListBuilder.create()
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-1.0F, -10.0F, -0.6F, 2.0F, 20.0F, 1.2F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-1.8F, -1.0F, -1.0F, 3.6F, 3.0F, 1.8F),
                PartPose.offsetAndRotation(0.0F, -10.0F, -7.4F, 0.0F, 0.0F, 0.52F));

        addHelmet(body);
        addArms(body);
        addLegs(root);
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void addHelmet(PartDefinition body) {
        PartDefinition helmet = body.addOrReplaceChild("helmet", CubeListBuilder.create()
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-11.0F, -3.0F, -11.0F, 22.0F, 3.0F, 22.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(-9.0F, -15.0F, -9.0F, 18.0F, 12.0F, 18.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(-7.0F, -17.0F, -7.0F, 14.0F, 2.0F, 14.0F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.0F, -18.0F, -5.0F, 10.0F, 1.0F, 10.0F)
                // Collar bolts.
                .texOffs(STEEL_U, STEEL_V).addBox(-9.0F, -3.5F, -12.0F, 2.0F, 2.0F, 1.5F)
                .texOffs(STEEL_U, STEEL_V).addBox(7.0F, -3.5F, -12.0F, 2.0F, 2.0F, 1.5F)
                .texOffs(STEEL_U, STEEL_V).addBox(-12.0F, -3.5F, -7.0F, 1.5F, 2.0F, 2.0F)
                .texOffs(STEEL_U, STEEL_V).addBox(10.5F, -3.5F, -7.0F, 1.5F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -20.0F, 0.0F));

        // Front glass is an octagonal cross of five non-overlapping boxes.
        // Twelve tangent bars form a real raised ring around it.
        helmet.addOrReplaceChild("front_glass", CubeListBuilder.create()
                        .texOffs(GLASS_U, GLASS_V).addBox(-4.0F, -12.5F, -10.4F, 8.0F, 8.0F, 1.0F)
                        .texOffs(GLASS_U, GLASS_V).addBox(-5.0F, -13.5F, -10.4F, 10.0F, 1.0F, 1.0F)
                        .texOffs(GLASS_U, GLASS_V).addBox(-5.0F, -4.5F, -10.4F, 10.0F, 1.0F, 1.0F)
                        .texOffs(GLASS_U, GLASS_V).addBox(-5.0F, -12.5F, -10.4F, 1.0F, 8.0F, 1.0F)
                        .texOffs(GLASS_U, GLASS_V).addBox(4.0F, -12.5F, -10.4F, 1.0F, 8.0F, 1.0F)
                        .texOffs(GLOW_U, GLOW_V).addBox(-2.8F, -11.5F, -10.8F, 1.0F, 4.0F, 0.35F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI * 2.0D / 12.0D;
            float x = (float) (Math.sin(angle) * 6.1D);
            float y = (float) (-8.5D - Math.cos(angle) * 6.1D);
            helmet.addOrReplaceChild("front_ring_" + i, CubeListBuilder.create()
                            .texOffs(BRASS_U, BRASS_V).addBox(-1.8F, -0.75F, -1.0F, 3.6F, 1.5F, 2.0F),
                    PartPose.offsetAndRotation(x, y, -10.7F, 0.0F, 0.0F, (float) angle));
        }

        // Side windows and their raised rings make the helmet readable from
        // every angle, including when the diver is turning toward a target.
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 9.7F;
            helmet.addOrReplaceChild("side_glass_" + side, CubeListBuilder.create()
                            .texOffs(GLASS_U, GLASS_V).addBox(x - 0.5F, -12.5F, -4.0F, 1.0F, 8.0F, 8.0F)
                            .texOffs(GLOW_U, GLOW_V).addBox(x + side * 0.55F, -10.5F, -2.0F, 0.3F, 3.0F, 1.0F),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI * 2.0D / 10.0D;
                float y = (float) (-8.5D - Math.cos(angle) * 5.4D);
                float z = (float) (Math.sin(angle) * 5.4D);
                helmet.addOrReplaceChild("side_ring_" + side + "_" + i, CubeListBuilder.create()
                                .texOffs(BRASS_U, BRASS_V).addBox(-0.8F, -0.7F, -1.7F, 1.6F, 1.4F, 3.4F),
                        PartPose.offsetAndRotation(x + side * 0.7F, y, z, (float) angle, 0.0F, 0.0F));
            }
        }

        // The top valve is a separate animated part. Its highest texel is at
        // y=-40 in root space, exactly four blocks above the soles at y=24.
        helmet.addOrReplaceChild("valve", CubeListBuilder.create()
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-3.5F, -2.0F, -3.5F, 7.0F, 2.0F, 7.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-1.2F, -3.0F, -1.2F, 2.4F, 1.0F, 2.4F)
                        .texOffs(STEEL_U, STEEL_V).addBox(-3.0F, -3.1F, -0.35F, 6.0F, 0.5F, 0.7F)
                        .texOffs(STEEL_U, STEEL_V).addBox(-0.35F, -3.1F, -3.0F, 0.7F, 0.5F, 6.0F),
                PartPose.offset(0.0F, -17.0F, 0.0F));
    }

    private static void addArms(PartDefinition body) {
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-5.0F, -1.0F, -5.0F, 10.0F, 4.0F, 10.0F)
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 12.0F, 8.0F)
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-4.0F, 10.0F, -4.0F, 8.0F, 12.0F, 8.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-4.5F, 19.0F, -4.5F, 9.0F, 3.0F, 9.0F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-3.5F, 22.0F, -3.5F, 7.0F, 4.0F, 7.0F),
                PartPose.offset(13.0F, -17.0F, 0.0F));

        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-5.0F, -1.0F, -5.0F, 10.0F, 4.0F, 10.0F)
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 12.0F, 8.0F)
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-4.0F, 10.0F, -4.0F, 8.0F, 12.0F, 8.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-4.5F, 19.0F, -4.5F, 9.0F, 3.0F, 9.0F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-3.5F, 22.0F, -3.5F, 7.0F, 4.0F, 7.0F),
                PartPose.offset(-13.0F, -17.0F, 0.0F));

        // A compact chain spool replaces the old three-block spear. The
        // projectile and the rendered links supply everything beyond the arm.
        rightArm.addOrReplaceChild("harpoon", CubeListBuilder.create()
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-4.5F, -5.0F, -4.5F, 9.0F, 11.0F, 9.0F)
                        .texOffs(STEEL_U, STEEL_V).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                        .texOffs(STEEL_U, STEEL_V).addBox(-5.0F, 3.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-2.0F, -2.0F, -6.0F, 4.0F, 7.0F, 2.0F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-2.5F, 6.0F, -2.5F, 5.0F, 4.0F, 5.0F),
                PartPose.offset(0.0F, 18.0F, -5.0F));
    }

    private static void addLegs(PartDefinition root) {
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.5F, 0.0F, -5.0F, 9.0F, 24.0F, 10.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.0F, 9.0F, -6.0F, 8.0F, 7.0F, 1.2F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.0F, 18.0F, -6.0F, 10.0F, 6.0F, 12.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-5.0F, 20.0F, -9.0F, 10.0F, 3.0F, 4.0F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.0F, 23.0F, -9.0F, 10.0F, 1.0F, 13.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.8F, 4.0F, -5.5F, 9.6F, 1.5F, 11.0F),
                PartPose.offset(5.5F, 0.0F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.5F, 0.0F, -5.0F, 9.0F, 24.0F, 10.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.0F, 9.0F, -6.0F, 8.0F, 7.0F, 1.2F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.0F, 18.0F, -6.0F, 10.0F, 6.0F, 12.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-5.0F, 20.0F, -9.0F, 10.0F, 3.0F, 4.0F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.0F, 23.0F, -9.0F, 10.0F, 1.0F, 13.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.8F, 4.0F, -5.5F, 9.6F, 1.5F, 11.0F),
                PartPose.offset(-5.5F, 0.0F, 0.0F));
    }

    @Override
    public void setupAnim(BrassDiverEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        float walk = entity.getWalkAmount(partialTick);
        float phase = entity.getWalkPhase(partialTick);
        float stride = Mth.cos(phase);
        float idle = Mth.sin(ageInTicks * 0.075F);
        float attackProgress = entity.getAttackProgress(ageInTicks);
        BrassDiverEntity.AttackType attack = entity.getAttackType();

        this.root.y = idle * 0.14F + Math.abs(Mth.sin(phase)) * 0.26F * walk;
        this.body.xRot = idle * 0.018F;
        this.body.zRot = stride * 0.025F * walk;
        this.helmet.yRot = netHeadYaw * DEG_TO_RAD * 0.72F;
        this.helmet.xRot = headPitch * DEG_TO_RAD * 0.58F + idle * 0.018F;
        this.valve.yRot = ageInTicks * 0.025F;

        this.leftLeg.xRot = stride * 0.58F * walk;
        this.rightLeg.xRot = -stride * 0.58F * walk;
        this.leftArm.xRot = -stride * 0.32F * walk + idle * 0.025F;
        this.rightArm.xRot = stride * 0.32F * walk - idle * 0.025F;
        this.leftArm.zRot = -0.08F;
        this.rightArm.zRot = 0.08F;

        if (attack == BrassDiverEntity.AttackType.CRUSH) {
            animateCrush(attackProgress, ageInTicks);
        } else if (attack == BrassDiverEntity.AttackType.HARPOON) {
            animateHarpoon(attackProgress);
        } else if (attack == BrassDiverEntity.AttackType.PRESSURE_BURST) {
            animatePressureBurst(attackProgress, ageInTicks);
        }
    }

    private void animateCrush(float t, float ageInTicks) {
        float windup = smooth(0.0F, 0.25F, t) * (1.0F - smooth(0.25F, 0.43F, t));
        float clamp = smooth(0.27F, 0.48F, t) * (1.0F - smooth(0.68F, 0.96F, t));
        this.leftArm.xRot = lerp(this.leftArm.xRot, -0.42F, windup);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -0.42F, windup);
        this.leftArm.zRot = lerp(this.leftArm.zRot, -0.72F, windup);
        this.rightArm.zRot = lerp(this.rightArm.zRot, 0.72F, windup);
        this.leftArm.xRot = lerp(this.leftArm.xRot, -1.22F, clamp);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -1.22F, clamp);
        this.leftArm.zRot = lerp(this.leftArm.zRot, 0.38F, clamp);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.38F, clamp);
        this.body.xRot += 0.17F * clamp;
        this.helmet.xRot += 0.13F * clamp;
        this.helmet.zRot = Mth.sin(ageInTicks * 1.7F) * 0.055F * clamp;
        this.root.y += 0.65F * clamp;
    }

    private void animateHarpoon(float t) {
        float draw = smooth(0.0F, 0.3F, t) * (1.0F - smooth(0.3F, 0.47F, t));
        float thrust = smooth(0.32F, 0.5F, t) * (1.0F - smooth(0.68F, 0.96F, t));
        this.rightArm.xRot = lerp(this.rightArm.xRot, 0.62F, draw);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.28F, draw);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -1.52F, thrust);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.12F, thrust);
        this.leftArm.xRot = lerp(this.leftArm.xRot, -0.92F, thrust);
        this.leftArm.zRot = lerp(this.leftArm.zRot, 0.3F, thrust);
        this.harpoon.xRot = -0.18F * draw + 0.12F * thrust;
        this.body.xRot += -0.13F * draw + 0.2F * thrust;
        this.helmet.xRot += 0.08F * thrust;
    }

    private void animatePressureBurst(float t, float ageInTicks) {
        float charge = smooth(0.0F, 0.34F, t) * (1.0F - smooth(0.74F, 1.0F, t));
        float vent = smooth(0.34F, 0.52F, t) * (1.0F - smooth(0.7F, 1.0F, t));
        this.root.y += 1.8F * charge;
        this.body.xRot += -0.16F * charge + 0.1F * vent;
        this.leftArm.xRot = lerp(this.leftArm.xRot, -0.35F, charge);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -0.35F, charge);
        this.leftArm.zRot = lerp(this.leftArm.zRot, -1.08F, charge);
        this.rightArm.zRot = lerp(this.rightArm.zRot, 1.08F, charge);
        this.helmet.xRot += -0.2F * charge;
        this.valve.yRot = ageInTicks * (0.08F + vent * 1.8F);
        this.valve.xRot = -0.38F * vent;
        this.valve.zRot = Mth.sin(ageInTicks * 1.3F) * 0.12F * vent;
    }

    private void resetPose() {
        this.root.x = 0.0F;
        this.root.y = 0.0F;
        this.root.z = 0.0F;
        this.root.xRot = 0.0F;
        this.root.yRot = 0.0F;
        this.root.zRot = 0.0F;
        this.body.xRot = 0.0F;
        this.body.yRot = 0.0F;
        this.body.zRot = 0.0F;
        this.helmet.xRot = 0.0F;
        this.helmet.yRot = 0.0F;
        this.helmet.zRot = 0.0F;
        this.valve.xRot = 0.0F;
        this.valve.yRot = 0.0F;
        this.valve.zRot = 0.0F;
        this.leftArm.xRot = 0.0F;
        this.leftArm.yRot = 0.0F;
        this.leftArm.zRot = 0.0F;
        this.rightArm.xRot = 0.0F;
        this.rightArm.yRot = 0.0F;
        this.rightArm.zRot = 0.0F;
        this.leftLeg.xRot = 0.0F;
        this.leftLeg.yRot = 0.0F;
        this.leftLeg.zRot = 0.0F;
        this.rightLeg.xRot = 0.0F;
        this.rightLeg.yRot = 0.0F;
        this.rightLeg.zRot = 0.0F;
        this.harpoon.xRot = 0.0F;
        this.harpoon.yRot = 0.0F;
        this.harpoon.zRot = 0.0F;
    }

    private static float smooth(float start, float end, float value) {
        float x = Mth.clamp((value - start) / (end - start), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * Mth.clamp(amount, 0.0F, 1.0F);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}

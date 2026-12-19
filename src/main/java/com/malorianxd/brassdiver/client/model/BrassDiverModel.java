package com.malorianxd.brassdiver.client.model;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector4f;
import net.minecraft.client.model.EntityModel;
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
import net.minecraft.world.phys.Vec3;

/**
 * Hand-built, box-modelled diving suit. All dimensions are in model pixels;
 * the silhouette is 64 pixels tall (four blocks) including the top valve.
 * The front of the model is negative Z, as in vanilla entity models.
 */
public class BrassDiverModel<T extends BrassDiverEntity> extends EntityModel<T> {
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
    private static final float REST_BODY_LEAN = 0.14F;
    private static final float REST_HELMET_COMPENSATION = -0.12F;
    private static final float REST_LEG_ANGLE = -0.09F;
    private static final float REST_KNEE_ANGLE = 0.15F;
    private static final float GROUND_Y = 24.0F;
    private static final double THIGH_LENGTH = 12.0D;
    private static final double SHIN_LENGTH = 6.0D;
    private static final double FOOT_HEIGHT = 6.0D;

    protected final ModelPart root;
    protected final ModelPart body;
    protected final ModelPart helmet;
    protected final ModelPart valve;
    protected final ModelPart leftArm;
    protected final ModelPart rightArm;
    protected final ModelPart leftElbow;
    protected final ModelPart rightElbow;
    protected final ModelPart leftLeg;
    protected final ModelPart rightLeg;
    protected final ModelPart leftKnee;
    protected final ModelPart rightKnee;
    protected final ModelPart leftFoot;
    protected final ModelPart rightFoot;
    protected final ModelPart harpoon;

    public BrassDiverModel(ModelPart root) {
        // EntityModel in 1.19.2 uses the no-arg constructor; the baked root
        // is kept explicitly (newer Minecraft versions changed this API).
        this.root = root;
        this.body = root.getChild("body");
        this.helmet = this.body.getChild("helmet");
        this.valve = this.helmet.getChild("valve");
        this.leftArm = this.body.getChild("left_arm");
        this.rightArm = this.body.getChild("right_arm");
        this.leftElbow = this.leftArm.getChild("left_elbow");
        this.rightElbow = this.rightArm.getChild("right_elbow");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.leftKnee = this.leftLeg.getChild("left_knee");
        this.rightKnee = this.rightLeg.getChild("right_knee");
        this.leftFoot = this.leftKnee.getChild("left_foot");
        this.rightFoot = this.rightKnee.getChild("right_foot");
        this.harpoon = this.rightElbow.getChild("harpoon");
    }

    /**
     * Returns the animated spool origin in the same model-parent space as the
     * render layer. This is deliberately computed from the actual bone chain,
     * rather than from a hard-coded offset beside the diver's body.
     */
    public Vec3 getHarpoonAnchor() {
        PoseStack anchorStack = new PoseStack();
        this.root.translateAndRotate(anchorStack);
        this.body.translateAndRotate(anchorStack);
        this.rightArm.translateAndRotate(anchorStack);
        this.rightElbow.translateAndRotate(anchorStack);
        this.harpoon.translateAndRotate(anchorStack);
        Vector4f point = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);
        point.transform(anchorStack.last().pose());
        point.perspectiveDivide();
        return new Vec3(point.x(), point.y(), point.z());
    }

    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(createMesh(), 256, 256);
    }

    /** Shared geometry for the ordinary model and variant-specific submodels. */
    protected static MeshDefinition createMesh() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Only actual contact planes are separated here. In particular the
        // belt/buckle/inset have explicit 0.1F gaps, not a shared overlay.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(SUIT_U, SUIT_V).addBox(-10.0F, -20.0F, -6.0F, 20.0F, 20.0F, 12.0F)
                .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-8.5F, -18.0F, -7.1F, 17.0F, 12.0F, 1.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(-11.0F, -22.0F, -8.0F, 22.0F, 3.0F, 16.0F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-0.6F, -18.0F, -7.6F, 1.2F, 12.0F, 0.8F)
                .texOffs(LEATHER_U, LEATHER_V).addBox(-11.0F, -6.0F, -7.1F, 22.0F, 4.0F, 14.2F)
                .texOffs(BRASS_U, BRASS_V).addBox(-3.0F, -6.2F, -8.0F, 6.0F, 4.4F, 0.8F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-1.0F, -5.2F, -8.9F, 2.0F, 2.0F, 0.8F)
                .texOffs(LEATHER_U, LEATHER_V).addBox(7.0F, -5.0F, -8.0F, 4.0F, 6.0F, 1.8F)
                .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-7.0F, -18.0F, 6.1F, 14.0F, 15.0F, 3.9F)
                .texOffs(BRASS_U, BRASS_V).addBox(-6.0F, -17.0F, 10.1F, 4.0F, 13.0F, 3.0F)
                .texOffs(BRASS_U, BRASS_V).addBox(2.0F, -17.0F, 10.1F, 4.0F, 13.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // A diagonal chest strap and its buckle are separate geometry, not a
        // painted-on humanoid texture. Their explicit Z offset keeps the faces
        // off the underlying chest and belt planes without a global overlay.
        body.addOrReplaceChild("chest_strap", CubeListBuilder.create()
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-1.0F, -10.0F, -0.6F, 2.0F, 20.0F, 1.2F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-1.8F, -1.0F, -1.0F, 3.6F, 3.0F, 1.8F),
                PartPose.offsetAndRotation(0.0F, -10.0F, -7.55F, 0.0F, 0.0F, 0.52F));

        addHelmet(body);
        addArms(body);
        addLegs(root);
        return mesh;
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
        addArm(body, "left_arm", "left_elbow", 13.0F, false);
        addArm(body, "right_arm", "right_elbow", -13.0F, true);
    }

    private static void addArm(PartDefinition body, String armName, String elbowName,
                               float x, boolean withSpool) {
        PartDefinition arm = body.addOrReplaceChild(armName, CubeListBuilder.create()
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-5.0F, -1.0F, -5.0F, 10.0F, 4.0F, 10.0F)
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 11.0F, 8.0F)
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-4.1F, 9.8F, -4.1F, 8.2F, 1.2F, 8.2F),
                PartPose.offset(x, -17.0F, 0.0F));

        // The elbow starts at y=11. Cuffs, hands and the spool now inherit
        // this joint instead of being rigidly attached to the shoulder. The
        // lower dark suit is 0.1F narrower than the upper suit; only the BRASS
        // cuff receives the targeted 0.15F deformation.
        PartDefinition elbow = arm.addOrReplaceChild(elbowName, CubeListBuilder.create()
                        .texOffs(DARK_SUIT_U, DARK_SUIT_V).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 11.0F, 8.0F)
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.1F, 1.0F, -4.1F, 8.2F, 6.5F, 8.2F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-4.5F, 8.0F, -4.5F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.15F))
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-3.5F, 11.0F, -3.5F, 7.0F, 4.0F, 7.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));

        if (withSpool) {
            // Old arm-space y=18 becomes elbow-space y=7 after the split.
            elbow.addOrReplaceChild("harpoon", CubeListBuilder.create()
                            .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-4.5F, -5.0F, -4.5F, 9.0F, 11.0F, 9.0F)
                            .texOffs(STEEL_U, STEEL_V).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                            .texOffs(STEEL_U, STEEL_V).addBox(-5.0F, 3.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                            .texOffs(BRASS_U, BRASS_V).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                            .texOffs(LEATHER_U, LEATHER_V).addBox(-2.0F, -2.0F, -6.0F, 4.0F, 7.0F, 2.0F)
                            .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-2.5F, 6.1F, -2.5F, 5.0F, 4.0F, 5.0F),
                    PartPose.offset(0.0F, 7.0F, -5.0F));
        }
    }

    private static void addLegs(PartDefinition root) {
        addLeg(root, "left_leg", "left_knee", "left_foot", 5.5F);
        addLeg(root, "right_leg", "right_knee", "right_foot", -5.5F);
    }

    private static void addLeg(PartDefinition root, String legName, String kneeName,
                               String footName, float x) {
        PartDefinition leg = root.addOrReplaceChild(legName, CubeListBuilder.create()
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.5F, 0.0F, -5.0F, 9.0F, 12.0F, 10.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.8F, 4.0F, -5.5F, 9.6F, 1.5F, 11.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.0F, 9.0F, -6.0F, 8.0F, 3.0F, 1.2F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.1F, 10.5F, -6.1F, 10.2F, 1.7F, 12.2F),
                PartPose.offset(x, 0.0F, 0.0F));

        // Root-space y=12–18 is the shin. Only six pixels remain here after
        // moving the heavy boot into its own child at root-space y=18.
        PartDefinition knee = leg.addOrReplaceChild(kneeName, CubeListBuilder.create()
                        .texOffs(SUIT_U, SUIT_V).addBox(-4.5F, 0.0F, -5.0F, 9.0F, 6.0F, 10.0F)
                        .texOffs(LEATHER_U, LEATHER_V).addBox(-4.0F, 0.0F, -6.0F, 8.0F, 4.0F, 1.2F),
                PartPose.offset(0.0F, 12.0F, 0.0F));

        // Root-space y=18–24 is now a real foot bone. The upper boot ends at
        // 5.85 and the slightly wider sole occupies 5.7–6.0: their outer bottom
        // faces are not coplanar, and the visible sole ends exactly at local 6.
        knee.addOrReplaceChild(footName, CubeListBuilder.create()
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.0F, 0.0F, -6.0F, 10.0F, 5.85F, 12.0F)
                        .texOffs(BRASS_U, BRASS_V).addBox(-5.1F, 2.0F, -9.0F, 10.2F, 3.0F, 4.0F)
                        .texOffs(DARK_BRASS_U, DARK_BRASS_V).addBox(-5.15F, 5.7F, -9.15F, 10.3F, 0.3F, 13.3F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        float walk = entity.getWalkAmount(partialTick);
        float phase = entity.getWalkPhase(partialTick);
        float stride = Mth.cos(phase);
        float idle = Mth.sin(ageInTicks * 0.075F);
        // ageInTicks is tickCount + partialTick, so both values remain smooth
        // between server ticks. Recovery freezes progress but not its weight.
        float attackProgress = entity.getAttackProgress(ageInTicks);
        float attackWeight = entity.getAttackWeight(ageInTicks);
        BrassDiverEntity.AttackType attack = entity.getAttackType();

        this.body.xRot = REST_BODY_LEAN;
        this.body.zRot = stride * 0.025F * walk;
        this.helmet.yRot = netHeadYaw * DEG_TO_RAD * 0.72F;
        this.helmet.xRot = REST_HELMET_COMPENSATION + headPitch * DEG_TO_RAD * 0.58F;
        this.valve.yRot = ageInTicks * 0.025F;

        float leftLift = Math.max(0.0F, -stride) * walk;
        float rightLift = Math.max(0.0F, stride) * walk;
        this.leftLeg.xRot = REST_LEG_ANGLE + stride * 0.58F * walk;
        this.rightLeg.xRot = REST_LEG_ANGLE - stride * 0.58F * walk;
        this.leftKnee.xRot = REST_KNEE_ANGLE + leftLift * 0.62F;
        this.rightKnee.xRot = REST_KNEE_ANGLE + rightLift * 0.62F;

        // Cancellation keeps the supporting sole flat. Only the lifting foot
        // receives an additional toe tilt; at rest both lifts are exactly zero.
        this.leftFoot.xRot = -(this.leftLeg.xRot + this.leftKnee.xRot);
        this.rightFoot.xRot = -(this.rightLeg.xRot + this.rightKnee.xRot);
        this.leftFoot.xRot += leftLift * 0.28F;
        this.rightFoot.xRot += rightLift * 0.28F;

        // Forward kinematics for 12-pixel thigh + 6-pixel shin + 6-pixel foot.
        // The lower sole defines the ground contact, preventing both sinking
        // and hovering instead of adding an arbitrary vertical bob to root.y.
        this.root.y = Math.min(
                groundOffset(this.leftLeg, this.leftKnee, this.leftFoot),
                groundOffset(this.rightLeg, this.rightKnee, this.rightFoot)
        );

        this.leftArm.xRot = -stride * 0.32F * walk + idle * 0.025F;
        this.rightArm.xRot = stride * 0.32F * walk - idle * 0.025F;
        this.leftArm.zRot = -0.08F;
        this.rightArm.zRot = 0.08F;
        this.leftElbow.xRot = -0.3F + Math.max(0.0F, stride) * 0.10F * walk;
        this.rightElbow.xRot = -0.3F + Math.max(0.0F, -stride) * 0.10F * walk;

        if (attack != BrassDiverEntity.AttackType.NONE && attackWeight > 0.0F) {
            AttackPose idlePose = new AttackPose(this);
            if (attack == BrassDiverEntity.AttackType.CRUSH) {
                animateCrush(attackProgress, ageInTicks);
            } else if (attack == BrassDiverEntity.AttackType.HARPOON) {
                animateHarpoon(attackProgress);
            } else if (attack == BrassDiverEntity.AttackType.DOOR_BASH) {
                animateDoorBash(attackProgress, ageInTicks);
            } else if (attack == BrassDiverEntity.AttackType.TUNNEL_GRAB) {
                animateTunnelGrab(attackProgress, ageInTicks);
            } else if (attack == BrassDiverEntity.AttackType.PRESSURE_BURST) {
                animatePressureBurst(attackProgress, ageInTicks);
            }
            blendAttackPose(idlePose, attackWeight);
        }
    }

    private void animateCrush(float t, float ageInTicks) {
        // Slow, readable windup followed by a linear 2.5-tick impact. The
        // impact itself deliberately does not use a smooth S-curve.
        float windup = smooth(0.0F, 0.30F, t) * (1.0F - linear(0.34F, 0.40F, t));
        float impact = linear(0.38F, 0.38F + 2.5F / 36.0F, t);
        float recover = smooth(0.64F, 0.96F, t);
        float strike = impact * (1.0F - recover);
        float recoil = smooth(0.46F, 0.54F, t) * (1.0F - smooth(0.54F, 0.88F, t));
        this.leftArm.xRot = lerp(this.leftArm.xRot, -0.55F, windup);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -0.55F, windup);
        this.leftArm.zRot = lerp(this.leftArm.zRot, -0.72F, windup);
        this.rightArm.zRot = lerp(this.rightArm.zRot, 0.72F, windup);
        this.leftArm.xRot = lerp(this.leftArm.xRot, -1.48F, strike);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -1.48F, strike);
        this.leftArm.zRot = lerp(this.leftArm.zRot, 0.30F, strike);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.30F, strike);
        this.leftElbow.xRot = lerp(this.leftElbow.xRot, -0.95F, strike);
        this.rightElbow.xRot = lerp(this.rightElbow.xRot, -0.95F, strike);
        this.body.xRot += 0.38F * strike - 0.14F * recoil;
        // Model Y points down, so positive root.y is the impact crouch.
        this.root.y += 0.85F * strike - 0.22F * recoil;
        this.helmet.xRot += 0.16F * strike;
        float shake = impact * (1.0F - smooth(0.44F, 0.60F, t));
        this.helmet.zRot += Mth.sin(ageInTicks * 2.7F) * 0.085F * shake;
        this.body.zRot += Mth.sin(ageInTicks * 2.1F) * 0.04F * shake;
    }

    private void animateHarpoon(float t) {
        float draw = smooth(0.0F, 0.32F, t) * (1.0F - linear(0.36F, 0.42F, t));
        // Three ticks at the 44-tick HARPOON duration: a sharp thrust after
        // the draw, followed by a separate weighted recoil.
        float impact = linear(0.40F, 0.40F + 3.0F / 44.0F, t);
        float recover = smooth(0.68F, 0.96F, t);
        float thrust = impact * (1.0F - recover);
        float recoil = smooth(0.50F, 0.58F, t) * (1.0F - smooth(0.58F, 0.90F, t));
        this.rightArm.xRot = lerp(this.rightArm.xRot, 0.65F, draw);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.32F, draw);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -1.65F, thrust);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.12F, thrust);
        this.rightElbow.xRot = lerp(this.rightElbow.xRot, -0.08F, thrust);
        this.leftArm.xRot = lerp(this.leftArm.xRot, -0.92F, thrust);
        this.leftArm.zRot = lerp(this.leftArm.zRot, 0.3F, thrust);
        this.leftElbow.xRot = lerp(this.leftElbow.xRot, -0.75F, thrust);
        this.harpoon.xRot = -0.25F * draw + 0.32F * thrust;
        this.body.xRot += -0.16F * draw + 0.34F * thrust - 0.12F * recoil;
        this.root.y += 0.55F * thrust - 0.18F * recoil;
        this.helmet.xRot += 0.12F * thrust;
    }

    private void animateDoorBash(float t, float ageInTicks) {
        float windup = smooth(0.0F, 0.32F, t) * (1.0F - linear(0.36F, 0.42F, t));
        float impact = linear(0.38F, 0.38F + 3.0F / 30.0F, t);
        float recover = smooth(0.68F, 0.96F, t);
        float strike = impact * (1.0F - recover);
        this.rightArm.xRot = lerp(this.rightArm.xRot, 0.85F, windup);
        this.rightArm.zRot = lerp(this.rightArm.zRot, -0.38F, windup);
        this.rightArm.xRot = lerp(this.rightArm.xRot, -1.72F, strike);
        this.rightArm.zRot = lerp(this.rightArm.zRot, 0.18F, strike);
        this.rightElbow.xRot = lerp(this.rightElbow.xRot, -0.08F, strike);
        this.harpoon.xRot = lerp(this.harpoon.xRot, 0.42F, windup);
        this.harpoon.xRot = lerp(this.harpoon.xRot, -0.28F, strike);
        this.body.xRot += -0.18F * windup + 0.48F * strike;
        this.root.y += 0.35F * windup + 0.75F * strike;
        this.helmet.xRot += 0.18F * strike;
        float shake = impact * (1.0F - smooth(0.46F, 0.62F, t));
        this.helmet.zRot += Mth.sin(ageInTicks * 2.6F) * 0.07F * shake;
    }

    private void animateTunnelGrab(float t, float ageInTicks) {
        float reach = smooth(0.0F, 0.30F, t) * (1.0F - smooth(0.82F, 1.0F, t));
        float hold = smooth(0.28F, 0.40F, t) * (1.0F - smooth(0.82F, 0.94F, t));
        float throwBack = smooth(0.84F, 0.94F, t);
        // The body itself crouches; root motion is not used as a substitute.
        this.body.xRot += 0.52F * reach + 0.16F * hold - 0.20F * throwBack;
        this.root.y += 0.85F * reach + 0.25F * hold;
        this.leftArm.xRot = lerp(this.leftArm.xRot, -1.72F, reach);
        this.leftArm.zRot = lerp(this.leftArm.zRot, -0.28F, reach);
        this.leftElbow.xRot = lerp(this.leftElbow.xRot, -0.12F, reach);
        this.leftArm.xRot += 0.42F * throwBack;
        this.rightArm.xRot = lerp(this.rightArm.xRot, 0.38F, hold);
        this.rightArm.zRot = lerp(this.rightArm.zRot, 0.42F, hold);
        this.helmet.xRot += 0.18F * reach - 0.12F * throwBack;
        this.helmet.zRot += Mth.sin(ageInTicks * 1.7F) * 0.045F * hold;
        this.valve.yRot += ageInTicks * 0.08F * hold;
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
        this.leftElbow.xRot = lerp(this.leftElbow.xRot, -0.55F, charge);
        this.rightElbow.xRot = lerp(this.rightElbow.xRot, -0.55F, charge);
        this.helmet.xRot += -0.2F * charge;
        this.valve.yRot = ageInTicks * (0.08F + vent * 1.8F);
        this.valve.xRot = -0.38F * vent;
        this.valve.zRot = Mth.sin(ageInTicks * 1.3F) * 0.12F * vent;
    }

    /** Mixes only attack-driven channels back to the current idle/walk pose. */
    private void blendAttackPose(AttackPose base, float weight) {
        float amount = Mth.clamp(weight, 0.0F, 1.0F);
        this.root.y = Mth.lerp(amount, base.rootY, this.root.y);
        this.body.xRot = Mth.lerp(amount, base.bodyXRot, this.body.xRot);
        this.body.zRot = Mth.lerp(amount, base.bodyZRot, this.body.zRot);
        this.helmet.xRot = Mth.lerp(amount, base.helmetXRot, this.helmet.xRot);
        this.helmet.zRot = Mth.lerp(amount, base.helmetZRot, this.helmet.zRot);
        this.valve.xRot = Mth.lerp(amount, base.valveXRot, this.valve.xRot);
        this.valve.yRot = Mth.lerp(amount, base.valveYRot, this.valve.yRot);
        this.valve.zRot = Mth.lerp(amount, base.valveZRot, this.valve.zRot);
        this.leftArm.xRot = Mth.lerp(amount, base.leftArmXRot, this.leftArm.xRot);
        this.leftArm.zRot = Mth.lerp(amount, base.leftArmZRot, this.leftArm.zRot);
        this.rightArm.xRot = Mth.lerp(amount, base.rightArmXRot, this.rightArm.xRot);
        this.rightArm.zRot = Mth.lerp(amount, base.rightArmZRot, this.rightArm.zRot);
        this.leftElbow.xRot = Mth.lerp(amount, base.leftElbowXRot, this.leftElbow.xRot);
        this.rightElbow.xRot = Mth.lerp(amount, base.rightElbowXRot, this.rightElbow.xRot);
        this.harpoon.xRot = Mth.lerp(amount, base.harpoonXRot, this.harpoon.xRot);
    }

    private static final class AttackPose {
        private final float rootY;
        private final float bodyXRot;
        private final float bodyZRot;
        private final float helmetXRot;
        private final float helmetZRot;
        private final float valveXRot;
        private final float valveYRot;
        private final float valveZRot;
        private final float leftArmXRot;
        private final float leftArmZRot;
        private final float rightArmXRot;
        private final float rightArmZRot;
        private final float leftElbowXRot;
        private final float rightElbowXRot;
        private final float harpoonXRot;

        private AttackPose(BrassDiverModel<?> model) {
            this.rootY = model.root.y;
            this.bodyXRot = model.body.xRot;
            this.bodyZRot = model.body.zRot;
            this.helmetXRot = model.helmet.xRot;
            this.helmetZRot = model.helmet.zRot;
            this.valveXRot = model.valve.xRot;
            this.valveYRot = model.valve.yRot;
            this.valveZRot = model.valve.zRot;
            this.leftArmXRot = model.leftArm.xRot;
            this.leftArmZRot = model.leftArm.zRot;
            this.rightArmXRot = model.rightArm.xRot;
            this.rightArmZRot = model.rightArm.zRot;
            this.leftElbowXRot = model.leftElbow.xRot;
            this.rightElbowXRot = model.rightElbow.xRot;
            this.harpoonXRot = model.harpoon.xRot;
        }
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
        this.leftElbow.xRot = 0.0F;
        this.leftElbow.yRot = 0.0F;
        this.leftElbow.zRot = 0.0F;
        this.rightElbow.xRot = 0.0F;
        this.rightElbow.yRot = 0.0F;
        this.rightElbow.zRot = 0.0F;
        this.leftLeg.xRot = 0.0F;
        this.leftLeg.yRot = 0.0F;
        this.leftLeg.zRot = 0.0F;
        this.rightLeg.xRot = 0.0F;
        this.rightLeg.yRot = 0.0F;
        this.rightLeg.zRot = 0.0F;
        this.leftKnee.xRot = 0.0F;
        this.leftKnee.yRot = 0.0F;
        this.leftKnee.zRot = 0.0F;
        this.rightKnee.xRot = 0.0F;
        this.rightKnee.yRot = 0.0F;
        this.rightKnee.zRot = 0.0F;
        this.leftFoot.xRot = 0.0F;
        this.leftFoot.yRot = 0.0F;
        this.leftFoot.zRot = 0.0F;
        this.rightFoot.xRot = 0.0F;
        this.rightFoot.yRot = 0.0F;
        this.rightFoot.zRot = 0.0F;
        this.harpoon.xRot = 0.0F;
        this.harpoon.yRot = 0.0F;
        this.harpoon.zRot = 0.0F;
    }

    protected static float groundOffset(ModelPart leg, ModelPart knee, ModelPart foot) {
        double thighAngle = leg.xRot;
        double shinAngle = thighAngle + knee.xRot;
        double footAngle = shinAngle + foot.xRot;
        double soleY = THIGH_LENGTH * Math.cos(thighAngle)
                + SHIN_LENGTH * Math.cos(shinAngle)
                + FOOT_HEIGHT * Math.cos(footAngle);
        return (float) (GROUND_Y - soleY);
    }

    private static float smooth(float start, float end, float value) {
        float x = Mth.clamp((value - start) / (end - start), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float linear(float start, float end, float value) {
        return Mth.clamp((value - start) / (end - start), 0.0F, 1.0F);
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

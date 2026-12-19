package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.CorruptedBrassDiverModel;
import com.malorianxd.brassdiver.entity.CorruptedBrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Renderer for the separate Broken Spear entity type. */
public final class CorruptedBrassDiverRenderer extends MobRenderer<CorruptedBrassDiverEntity, CorruptedBrassDiverModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/broken_spear.png"
    );
    private static final ResourceLocation HALO_TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/broken_spear_halo.png"
    );
    private static final RenderType HALO_RENDER_TYPE = RenderType.entityTranslucentEmissive(HALO_TEXTURE);
    private static final float RED = 1.0F;
    private static final float GREEN = 26.0F / 255.0F;
    private static final float BLUE = 26.0F / 255.0F;
    private static final int HALO_SEGMENTS = 20;

    public CorruptedBrassDiverRenderer(EntityRendererProvider.Context context) {
        super(context, new CorruptedBrassDiverModel(
                context.bakeLayer(CorruptedBrassDiverModel.LAYER_LOCATION)), 1.05F);
        this.addLayer(new CorruptedBrassDiverEyesLayer(this));
    }

    @Override
    public void render(CorruptedBrassDiverEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // The dispatcher has applied only the entity translation here.  Draw
        // the world-aligned cone before LivingEntityRenderer applies its pose.
        this.renderHalo(entity, partialTicks, poseStack, buffer);
        ChainRenderer.render(entity, partialTicks, poseStack, buffer, packedLight);
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        this.spawnRedDust(entity, partialTicks);
    }

    @Override
    protected RenderType getRenderType(CorruptedBrassDiverEntity entity, boolean bodyVisible,
                                       boolean translucentBody, boolean glowing) {
        if (bodyVisible && !translucentBody) {
            return RenderType.entityTranslucent(TEXTURE);
        }
        return super.getRenderType(entity, bodyVisible, translucentBody, glowing);
    }

    @Override
    public ResourceLocation getTextureLocation(CorruptedBrassDiverEntity entity) {
        return TEXTURE;
    }

    private void renderHalo(CorruptedBrassDiverEntity entity, float partialTick,
                            PoseStack poseStack, MultiBufferSource buffer) {
        if (!entity.isAlive() || entity.isInvisible()) {
            return;
        }
        Vec3 forward = entity.getViewVector(partialTick);
        if (forward.lengthSqr() < 1.0E-8D) {
            return;
        }
        forward = forward.normalize();
        Vec3 reference = Math.abs(forward.y) > 0.92D
                ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 side = forward.cross(reference).normalize();
        Vec3 up = side.cross(forward).normalize();
        Vec3 origin = new Vec3(0.0D, entity.getEyeHeight(), 0.0D).add(forward.scale(0.28D));
        float age = entity.tickCount + partialTick;
        float glow = entity.getCorruptedGlowAlpha(age);
        VertexConsumer consumer = buffer.getBuffer(HALO_RENDER_TYPE);
        poseStack.pushPose();
        try {
            PoseStack.Pose pose = poseStack.last();
            for (int ring = 0; ring < 4; ring++) {
                float t0 = ring / 4.0F;
                float t1 = (ring + 1) / 4.0F;
                for (int i = 0; i < HALO_SEGMENTS; i++) {
                    double a0 = i * Math.PI * 2.0D / HALO_SEGMENTS;
                    double a1 = (i + 1) * Math.PI * 2.0D / HALO_SEGMENTS;
                    Vec3 p00 = conePoint(origin, forward, side, up, t0, a0);
                    Vec3 p01 = conePoint(origin, forward, side, up, t0, a1);
                    Vec3 p10 = conePoint(origin, forward, side, up, t1, a0);
                    Vec3 p11 = conePoint(origin, forward, side, up, t1, a1);
                    float alpha0 = haloAlpha(glow, t0);
                    float alpha1 = haloAlpha(glow, t1);
                    Vec3 n0 = side.scale(Math.cos(a0)).add(up.scale(Math.sin(a0))).normalize();
                    Vec3 n1 = side.scale(Math.cos(a1)).add(up.scale(Math.sin(a1))).normalize();
                    vertex(consumer, pose, p00, 0.0F, 0.0F, n0, alpha0);
                    vertex(consumer, pose, p10, 0.0F, 1.0F, n0, alpha1);
                    vertex(consumer, pose, p11, 1.0F, 1.0F, n1, alpha1);
                    vertex(consumer, pose, p01, 1.0F, 0.0F, n1, alpha0);
                }
            }
        } finally {
            poseStack.popPose();
        }
    }

    private static Vec3 conePoint(Vec3 origin, Vec3 forward, Vec3 side, Vec3 up,
                                  float t, double angle) {
        double radius = 0.08D + 0.72D * t;
        return origin.add(forward.scale(3.0D * t))
                .add(side.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));
    }

    private static float haloAlpha(float glow, float t) {
        float fade = (1.0F - t) * (1.0F - t);
        return Mth.clamp(glow * fade * 0.34F, 0.0F, 1.0F);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 position,
                               float u, float v, Vec3 normal, float alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        consumer.vertex(matrix, (float) position.x, (float) position.y, (float) position.z)
                .color(RED, GREEN, BLUE, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728640)
                .normal(normalMatrix, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();
    }

    private void spawnRedDust(CorruptedBrassDiverEntity entity, float partialTick) {
        if (!entity.level.isClientSide || !entity.isAlive() || entity.getRandom().nextInt(14) != 0) {
            return;
        }
        Vec3 forward = entity.getViewVector(partialTick);
        if (forward.lengthSqr() < 1.0E-8D) {
            return;
        }
        Vec3 pos = entity.getEyePosition().add(forward.normalize().scale(0.72D));
        entity.level.addParticle(new DustParticleOptions(new Vector3f(RED, GREEN, BLUE), 1.0F),
                pos.x, pos.y, pos.z,
                (entity.getRandom().nextDouble() - 0.5D) * 0.08D,
                0.035D,
                (entity.getRandom().nextDouble() - 0.5D) * 0.08D);
    }
}

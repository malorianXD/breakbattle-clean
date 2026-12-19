package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** draws individual interlocking links from the diver's spool to its hook. */
final class ChainRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/chain_link.png"
    );
    private static final int CHAIN_LIGHT = LightTexture.pack(12, 12);

    private ChainRenderer() {
    }

    static void render(BrassDiverEntity diver, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource) {
        Entity endpoint = diver.getChainEndpoint();
        if (endpoint == null || endpoint == diver) {
            return;
        }

        double angle = Mth.lerp(partialTick, diver.yBodyRotO, diver.yBodyRot)
                * Math.PI / 180.0D + Math.PI / 2.0D;
        double localX = -0.72D;
        double localY = 2.45D;
        double localZ = -0.65D;
        double offsetX = Math.cos(angle) * localZ + Math.sin(angle) * localX;
        double offsetZ = Math.sin(angle) * localZ - Math.cos(angle) * localX;
        Vec3 start = new Vec3(
                Mth.lerp(partialTick, diver.xo, diver.getX()) + offsetX,
                Mth.lerp(partialTick, diver.yo, diver.getY()) + localY,
                Mth.lerp(partialTick, diver.zo, diver.getZ()) + offsetZ
        );
        Vec3 end = endpoint.getPosition(partialTick);
        if (endpoint instanceof LivingEntity) {
            end = end.add(0.0D, endpoint.getBbHeight() * 0.55D, 0.0D);
        }

        Vec3 delta = end.subtract(start);
        double distance = delta.length();
        if (distance < 0.15D) {
            return;
        }
        Vec3 direction = delta.scale(1.0D / distance);
        Vec3 reference = Math.abs(direction.y) > 0.92D
                ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 side = direction.cross(reference).normalize();
        Vec3 up = side.cross(direction).normalize();

        poseStack.pushPose();
        poseStack.translate(offsetX, localY, offsetZ);
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normalPose = poseStack.last().normal();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        boolean taut = diver.isChaining();
        int links = Mth.clamp(Mth.ceil(distance / 0.34D), 4, 64);
        double halfLength = distance / links * 0.62D;
        double halfWidth = taut ? 0.075D : 0.065D;
        for (int i = 0; i < links; i++) {
            double t = (i + 0.5D) / links;
            Vec3 center = delta.scale(t);
            double sag = taut
                    ? Math.sin((diver.tickCount + partialTick) * 0.7D + i * 1.9D) * 0.006D
                    : Math.sin(t * Math.PI) * 0.16D;
            center = center.add(0.0D, -sag, 0.0D);

            double roll = (i & 1) == 0 ? 0.0D : Math.PI / 2.0D;
            Vec3 axis = side.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
            Vec3 normal = direction.cross(axis).normalize();
            Vec3 along = direction.scale(halfLength);
            Vec3 across = axis.scale(halfWidth);

            vertex(consumer, pose, normalPose, center.subtract(along).subtract(across), 0.0F, 1.0F, normal);
            vertex(consumer, pose, normalPose, center.subtract(along).add(across), 0.0F, 0.0F, normal);
            vertex(consumer, pose, normalPose, center.add(along).add(across), 1.0F, 0.0F, normal);
            vertex(consumer, pose, normalPose, center.add(along).subtract(across), 1.0F, 1.0F, normal);
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normalPose,
                               Vec3 position, float u, float v, Vec3 normal) {
        consumer.vertex(pose, (float) position.x, (float) position.y, (float) position.z)
                .color(0.62F, 0.68F, 0.72F, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(CHAIN_LIGHT)
                .normal(normalPose, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();
    }
}

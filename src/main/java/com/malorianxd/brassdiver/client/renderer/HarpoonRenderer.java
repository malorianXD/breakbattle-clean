package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.HarpoonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A small billboarded hook; the chain itself is rendered by the diver. */
public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/chain_hook.png"
    );

    public HarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.18F;
    }

    @Override
    public void render(HarpoonEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normalPose = poseStack.last().normal();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        vertex(consumer, pose, normalPose, -0.24F, -0.24F, 0.0F, 1.0F, packedLight);
        vertex(consumer, pose, normalPose, -0.24F, 0.24F, 0.0F, 0.0F, packedLight);
        vertex(consumer, pose, normalPose, 0.24F, 0.24F, 1.0F, 0.0F, packedLight);
        vertex(consumer, pose, normalPose, 0.24F, -0.24F, 1.0F, 1.0F, packedLight);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normalPose,
                               float x, float y, float u, float v, int packedLight) {
        consumer.vertex(pose, x, y, 0.0F)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(normalPose, 0.0F, 0.0F, 1.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity entity) {
        return TEXTURE;
    }
}

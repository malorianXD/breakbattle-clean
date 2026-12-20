package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.BrassDiverModel;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BrassDiverRenderer extends MobRenderer<BrassDiverEntity, BrassDiverModel<BrassDiverEntity>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/brass_diver.png"
    );

    public BrassDiverRenderer(EntityRendererProvider.Context context) {
        super(context, new BrassDiverModel<>(context.bakeLayer(BrassDiverModel.LAYER_LOCATION)), 1.05F);
        this.addLayer(new BrassDiverEyesLayer(this));
    }

    @Override
    public void render(BrassDiverEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // The dispatcher has applied only the entity translation at this point.
        // LivingEntityRenderer applies yBodyRot, model scale and model translation
        // inside super.render, so the world-space chain must be drawn before it.
        ChainRenderer.render(entity, partialTicks, poseStack, buffer, packedLight);
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    protected RenderType getRenderType(BrassDiverEntity entity, boolean bodyVisible,
                                       boolean translucentBody, boolean glowing) {
        if (bodyVisible && !translucentBody) {
            // Cutout rendering does not alpha-blend the dark glass. Opaque
            // atlas texels stay opaque in this pass; only glass alpha blends.
            // Invisible/translucent bodies and outlines retain vanilla logic.
            return RenderType.entityTranslucent(this.getTextureLocation(entity));
        }
        return super.getRenderType(entity, bodyVisible, translucentBody, glowing);
    }

    @Override
    public ResourceLocation getTextureLocation(BrassDiverEntity entity) {
        return TEXTURE;
    }
}

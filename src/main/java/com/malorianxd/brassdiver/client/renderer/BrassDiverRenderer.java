package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.BrassDiverModel;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

public class BrassDiverRenderer extends MobRenderer<BrassDiverEntity, BrassDiverModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/brass_diver.png"
    );

    public BrassDiverRenderer(EntityRendererProvider.Context context) {
        super(context, new BrassDiverModel(context.bakeLayer(BrassDiverModel.LAYER_LOCATION)), 1.05F);
        this.addLayer(new BrassDiverEyesLayer(this));
        this.addLayer(new RenderLayer<BrassDiverEntity, BrassDiverModel>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                               BrassDiverEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                ChainRenderer.render(entity, partialTick, poseStack, bufferSource,
                        BrassDiverRenderer.this.getModel(), entity.getPosition(partialTick),
                        BrassDiverRenderer.this.getRenderOffset(entity, partialTick), packedLight);
            }
        });
    }

    @Override
    protected RenderType getRenderType(BrassDiverEntity entity, boolean bodyVisible,
                                       boolean translucentBody, boolean glowing) {
        if (bodyVisible && !translucentBody) {
            // Cutout rendering does not alpha-blend the dark glass. Opaque
            // atlas texels stay opaque in this pass; only glass alpha blends.
            // Invisible/translucent bodies and outlines retain vanilla logic.
            return RenderType.entityTranslucent(TEXTURE);
        }
        return super.getRenderType(entity, bodyVisible, translucentBody, glowing);
    }

    @Override
    public ResourceLocation getTextureLocation(BrassDiverEntity entity) {
        return TEXTURE;
    }
}

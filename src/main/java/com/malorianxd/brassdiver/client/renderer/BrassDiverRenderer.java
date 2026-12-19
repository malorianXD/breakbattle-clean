package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.BrassDiverModel;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BrassDiverRenderer extends MobRenderer<BrassDiverEntity, BrassDiverModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/brass_diver.png"
    );

    public BrassDiverRenderer(EntityRendererProvider.Context context) {
        super(context, new BrassDiverModel(context.bakeLayer(BrassDiverModel.LAYER_LOCATION)), 1.05F);
    }

    @Override
    public void render(BrassDiverEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        ChainRenderer.render(entity, partialTick, poseStack, bufferSource);
    }

    @Override
    public ResourceLocation getTextureLocation(BrassDiverEntity entity) {
        return TEXTURE;
    }
}

package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.PlayerHarpoonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Uses the same volumetric links and oriented 3D tip as the diver's chain. */
public final class PlayerHarpoonRenderer extends EntityRenderer<PlayerHarpoonEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/chain_hook.png"
    );

    public PlayerHarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.12F;
    }

    @Override
    public void render(PlayerHarpoonEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        ChainRenderer.render(entity, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerHarpoonEntity entity) {
        return TEXTURE;
    }
}

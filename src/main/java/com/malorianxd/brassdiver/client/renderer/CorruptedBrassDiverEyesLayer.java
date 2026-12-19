package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.CorruptedBrassDiverModel;
import com.malorianxd.brassdiver.entity.CorruptedBrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Full-bright #FF1A1A optics with a shared, periodically varying alpha. */
public final class CorruptedBrassDiverEyesLayer extends EyesLayer<CorruptedBrassDiverEntity, CorruptedBrassDiverModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/broken_spear_eyes.png"
    );
    private static final RenderType VISOR_GLOW = RenderType.eyes(TEXTURE);

    public CorruptedBrassDiverEyesLayer(RenderLayerParent<CorruptedBrassDiverEntity, CorruptedBrassDiverModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       CorruptedBrassDiverEntity entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        VertexConsumer consumer = buffer.getBuffer(this.renderType());
        float alpha = entity.getCorruptedGlowAlpha(ageInTicks);
        if (entity.isStalking()) {
            alpha = Math.max(alpha, 0.90F);
        }
        this.getParentModel().renderToBuffer(poseStack, consumer, 15728640,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
    }

    @Override
    public RenderType renderType() {
        return VISOR_GLOW;
    }
}

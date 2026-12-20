package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.BrassDiverModel;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Full-bright narrow indicator only; the glass and all other atlas texels are transparent. */
public final class BrassDiverEyesLayer extends EyesLayer<BrassDiverEntity, BrassDiverModel<BrassDiverEntity>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/brass_diver_eyes.png"
    );
    private static final RenderType VISOR_GLOW = RenderType.eyes(TEXTURE);

    public BrassDiverEyesLayer(RenderLayerParent<BrassDiverEntity, BrassDiverModel<BrassDiverEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       BrassDiverEntity entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount,
                partialTick, ageInTicks, netHeadYaw, headPitch);
        if (entity.isStalking()) {
            // The normal visor is unchanged. Observation adds a restrained
            // emissive pass so the watching diver reads clearly in fog.
            VertexConsumer consumer = buffer.getBuffer(this.renderType());
            this.getParentModel().renderToBuffer(poseStack, consumer, 15728640,
                    OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 0.35F);
        }
    }

    @Override
    public RenderType renderType() {
        return VISOR_GLOW;
    }
}

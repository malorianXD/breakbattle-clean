package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.HarpoonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Renders the flying head as oriented, world-anchored 3D geometry. */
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
        Vec3 direction = entity.getDeltaMovement();
        if (direction.lengthSqr() < 1.0E-8D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        poseStack.pushPose();
        ChainRenderer.renderHook(poseStack, bufferSource, Vec3.ZERO, direction, false, packedLight);
        poseStack.popPose();
    }

    /**
     * Shared endpoint policy for the flying head and the attached chain layer.
     * The projectile is discarded on impact, so ChainRenderer calls this method
     * for the living target while drawing the embedded hook and final links.
     */
    static Vec3 getEndpointPosition(Entity endpoint, float partialTick, boolean attached) {
        if (attached && endpoint instanceof LivingEntity) {
            LivingEntity target = (LivingEntity) endpoint;
            double targetX = Mth.lerp(partialTick, target.xo, target.getX());
            double targetY = Mth.lerp(partialTick, target.yo, target.getY())
                    + target.getBbHeight() * 0.65D;
            double targetZ = Mth.lerp(partialTick, target.zo, target.getZ());
            return new Vec3(targetX, targetY, targetZ);
        }
        return endpoint.getPosition(partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity entity) {
        return TEXTURE;
    }
}

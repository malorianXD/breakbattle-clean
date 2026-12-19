package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.CorruptedBrassDiverModel;
import com.malorianxd.brassdiver.entity.CorruptedBrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Renderer for the separate Broken Spear entity type. */
public final class CorruptedBrassDiverRenderer extends MobRenderer<CorruptedBrassDiverEntity, CorruptedBrassDiverModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/broken_spear.png"
    );
    private static final float RED = 1.0F;
    private static final float GREEN = 26.0F / 255.0F;
    private static final float BLUE = 26.0F / 255.0F;

    public CorruptedBrassDiverRenderer(EntityRendererProvider.Context context) {
        super(context, new CorruptedBrassDiverModel(
                context.bakeLayer(CorruptedBrassDiverModel.LAYER_LOCATION)), 1.05F);
        this.addLayer(new CorruptedBrassDiverEyesLayer(this));
    }

    @Override
    public void render(CorruptedBrassDiverEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // No geometric light cone or halo is drawn. The cracked emissive eyes,
        // server light block and these rare dust particles provide the glow.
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

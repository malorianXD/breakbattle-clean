package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.HarpoonEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Uses the vanilla arrow transform with a dedicated brass/steel texture. */
public class HarpoonRenderer extends ArrowRenderer<HarpoonEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/harpoon.png"
    );

    public HarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity entity) {
        return TEXTURE;
    }
}

package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.BrassDiverModel;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import net.minecraft.client.renderer.RenderType;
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
    public RenderType renderType() {
        return VISOR_GLOW;
    }
}

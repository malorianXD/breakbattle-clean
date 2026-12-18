package com.malorianxd.brassdiver;

import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.registry.ModEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BrassDiverMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModCommonEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.BRASS_DIVER.get(), BrassDiverEntity.createAttributes().build());
    }

    private ModCommonEvents() {
    }
}

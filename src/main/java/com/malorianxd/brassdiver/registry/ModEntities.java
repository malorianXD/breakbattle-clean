package com.malorianxd.brassdiver.registry;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.entity.HarpoonEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BrassDiverMod.MOD_ID);

    public static final RegistryObject<EntityType<BrassDiverEntity>> BRASS_DIVER =
            ENTITIES.register("brass_diver", () -> EntityType.Builder
                    .of(BrassDiverEntity::new, MobCategory.MONSTER)
                    .sized(1.35F, 3.85F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(new ResourceLocation(BrassDiverMod.MOD_ID, "brass_diver").toString()));

    public static final RegistryObject<EntityType<HarpoonEntity>> HARPOON =
            ENTITIES.register("harpoon", () -> EntityType.Builder
                    .of((EntityType.EntityFactory<HarpoonEntity>) HarpoonEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(new ResourceLocation(BrassDiverMod.MOD_ID, "harpoon").toString()));

    private ModEntities() {
    }
}

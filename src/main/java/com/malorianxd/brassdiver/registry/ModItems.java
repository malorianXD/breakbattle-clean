package com.malorianxd.brassdiver.registry;

import com.malorianxd.brassdiver.BrassDiverMod;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BrassDiverMod.MOD_ID);

    public static final RegistryObject<Item> BRASS_DIVER_SPAWN_EGG = ITEMS.register(
            "brass_diver_spawn_egg",
            () -> new ForgeSpawnEggItem(
                    ModEntities.BRASS_DIVER,
                    0x8B5A2B,
                    0x102A2D,
                    new Item.Properties().tab(CreativeModeTab.TAB_MISC)
            )
    );

    private ModItems() {
    }
}

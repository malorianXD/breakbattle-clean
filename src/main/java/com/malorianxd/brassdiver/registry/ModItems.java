package com.malorianxd.brassdiver.registry;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.item.HarpoonGunItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BrassDiverMod.MOD_ID);

    public static final RegistryObject<Item> HARPOON_GUN = ITEMS.register(
            "harpoon_gun",
            () -> new HarpoonGunItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(250)
                    .tab(BrassDiverMod.CREATIVE_TAB))
    );

    public static final RegistryObject<Item> BROKEN_SPEAR_SPAWN_EGG = ITEMS.register(
            "broken_spear_spawn_egg",
            () -> new ForgeSpawnEggItem(
                    ModEntities.BROKEN_SPEAR,
                    0x2A3B32,
                    0xC81D1D,
                    new Item.Properties().tab(BrassDiverMod.CREATIVE_TAB)
            )
    );

    public static final RegistryObject<Item> BROKEN_SPOOL = ITEMS.register(
            "broken_spool",
            () -> new Item(new Item.Properties().tab(BrassDiverMod.CREATIVE_TAB))
    );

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

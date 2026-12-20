package com.malorianxd.breakbattle.registry;

import com.malorianxd.breakbattle.BreakBattleMod;
import com.malorianxd.breakbattle.item.BoomboxItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BreakBattleMod.MOD_ID);
    public static final RegistryObject<Item> BOOMBOX = ITEMS.register("boombox",
            () -> new BoomboxItem(new Item.Properties().stacksTo(1).tab(BreakBattleMod.CREATIVE_TAB)));
    private ModItems() {}
}

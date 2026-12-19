package com.malorianxd.brassdiver;

import com.malorianxd.brassdiver.registry.ModEntities;
import com.malorianxd.brassdiver.registry.ModItems;
import com.malorianxd.brassdiver.registry.ModSounds;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(BrassDiverMod.MOD_ID)
public final class BrassDiverMod {
    public static final String MOD_ID = "brassdiver";

    public BrassDiverMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        // Deliberately no SpawnPlacements or biome modifier: the server-side
        // Director Spawner is the only automatic source of Brass Divers.
    }
}

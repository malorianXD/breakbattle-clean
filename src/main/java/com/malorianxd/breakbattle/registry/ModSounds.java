package com.malorianxd.breakbattle.registry;

import com.malorianxd.breakbattle.BreakBattleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BreakBattleMod.MOD_ID);
    public static final RegistryObject<SoundEvent> BATTLE_TRACK = SOUNDS.register("battle_track",
            () -> new SoundEvent(new ResourceLocation(BreakBattleMod.MOD_ID, "battle_track")));
    private ModSounds() {}
}

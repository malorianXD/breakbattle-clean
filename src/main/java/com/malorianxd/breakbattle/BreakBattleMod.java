package com.malorianxd.breakbattle;

import com.malorianxd.breakbattle.battle.BattleSession;
import com.malorianxd.breakbattle.command.DanceCommand;
import com.malorianxd.breakbattle.registry.ModItems;
import com.malorianxd.breakbattle.registry.ModSounds;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(BreakBattleMod.MOD_ID)
public final class BreakBattleMod {
    public static final String MOD_ID = "breakbattle";
    public static final CreativeModeTab CREATIVE_TAB = new CreativeModeTab(MOD_ID) {
        @Override public ItemStack makeIcon() { return new ItemStack(ModItems.BOOMBOX.get()); }
    };

    public BreakBattleMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        BattleNetwork.register();
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new BattleSession.Events());
        MinecraftForge.EVENT_BUS.addListener(DanceCommand::register);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) BattleSession.tick(event.getServer());
    }

    @SubscribeEvent
    public void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) BattleSession.onLogout(player);
    }
}

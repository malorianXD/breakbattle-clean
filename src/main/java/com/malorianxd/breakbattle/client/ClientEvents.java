package com.malorianxd.breakbattle.client;

import com.malorianxd.breakbattle.BattleNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "breakbattle", value = Dist.CLIENT)
public final class ClientEvents {
    private static KeyMapping[] lanes;
    private ClientEvents() {}

    @Mod.EventBusSubscriber(modid = "breakbattle", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) {
            lanes = new KeyMapping[] {
                    new KeyMapping("key.breakbattle.lane_left", KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT, "key.categories.breakbattle"),
                    new KeyMapping("key.breakbattle.lane_down", KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_DOWN, "key.categories.breakbattle"),
                    new KeyMapping("key.breakbattle.lane_up", KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UP, "key.categories.breakbattle"),
                    new KeyMapping("key.breakbattle.lane_right", KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT, "key.categories.breakbattle")
            };
            for (KeyMapping lane : lanes) event.register(lane);
        }
    }

    @SubscribeEvent public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || lanes == null || !ClientBattleState.isLocalActive()) return;
        for (int i = 0; i < lanes.length; i++) while (lanes[i].consumeClick()) BattleNetwork.sendInput(i);
    }

    @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type() || !ClientBattleState.isLocalActive()) return;
        Minecraft mc = Minecraft.getInstance();
        BattleNetwork.State state = ClientBattleState.get();
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        int laneWidth = 32, gap = 8, total = laneWidth * 4 + gap * 3;
        int left = (width - total) / 2, targetY = height - 82;
        GuiComponent.fill(event.getPoseStack(), left - 12, targetY - 118, left + total + 12, targetY + 28, 0xA9000000);
        String[] glyphs = {"←", "↓", "↑", "→"};
        for (int lane = 0; lane < 4; lane++) {
            int x = left + lane * (laneWidth + gap);
            GuiComponent.fill(event.getPoseStack(), x, targetY - 108, x + laneWidth, targetY + 20, 0x55222222);
            GuiComponent.fill(event.getPoseStack(), x, targetY - 2, x + laneWidth, targetY + 2, 0xFFFFD447);
            for (int note = 0; note < 9; note++) {
                int beat = (state.elapsed() / 12) + note + 1;
                int direction = Math.floorMod(beat * 7 + 3, 4);
                if (direction != lane) continue;
                int y = targetY - (int) (((beat * 12 - state.elapsed()) / 36.0) * 105.0);
                if (y >= targetY - 108 && y <= targetY + 20)
                    mc.font.drawShadow(event.getPoseStack(), glyphs[direction], x + 10, y, 0xFFFFFFFF);
            }
        }
        int score = state.activeIndex() == 0 ? state.firstScore() : state.secondScore();
        int seconds = Math.max(0, 15 - state.elapsed() / 20);
        mc.font.drawShadow(event.getPoseStack(), Component.translatable("hud.breakbattle.score", score, seconds), left, targetY - 132, 0xFFFFFFFF);
        mc.font.drawShadow(event.getPoseStack(), Component.translatable("hud.breakbattle.controls"), left - 6, targetY + 32, 0xFFEAEAEA);
    }
}

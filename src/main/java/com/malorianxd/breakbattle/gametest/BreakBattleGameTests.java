package com.malorianxd.breakbattle.gametest;

import com.malorianxd.breakbattle.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;

@GameTestHolder("breakbattle")
public final class BreakBattleGameTests {
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void boomboxItemIsRegistered(GameTestHelper helper) {
        helper.assertTrue(ModItems.BOOMBOX.isPresent(), "Boombox registry entry should exist");
        helper.succeed();
    }
    private BreakBattleGameTests() {}
}

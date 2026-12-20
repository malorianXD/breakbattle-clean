package com.malorianxd.breakbattle.gametest;

import com.malorianxd.breakbattle.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("breakbattle")
@PrefixGameTestTemplate(false)
public final class BreakBattleGameTests {
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void boomboxItemIsRegistered(GameTestHelper helper) {
        if (!ModItems.BOOMBOX.isPresent()) helper.fail("Boombox registry entry should exist");
        helper.succeed();
    }
    private BreakBattleGameTests() {}
}

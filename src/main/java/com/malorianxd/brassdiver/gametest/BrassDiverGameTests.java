package com.malorianxd.brassdiver.gametest;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.entity.HarpoonEntity;
import com.malorianxd.brassdiver.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Server-side checks for the real entity, chain projectile and walk cycle. */
@GameTestHolder(BrassDiverMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrassDiverGameTests {
    private static final String TEMPLATE = "brassdiver_test";
    private static final BlockPos DIVER_POS = new BlockPos(17, 2, 17);

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void attributesAndDimensions(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        if (!check(helper, diver.getMaxHealth() == 300.0F, "Expected 300 max health", diver)
                || !check(helper, diver.getAttributeValue(Attributes.ATTACK_DAMAGE) == 32.0D,
                        "Expected 32 attack damage", diver)
                || !check(helper, Math.abs(diver.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.275D) < 1.0E-6D,
                        "Expected base movement speed 0.275 (exactly +10%)", diver)
                || !check(helper, diver.getAmbientSoundInterval() == 1200,
                        "Ambient sounds must use only the long vanilla timer", diver)
                || !check(helper, diver.getBbWidth() == 1.35F && diver.getBbHeight() == 3.85F,
                        "Unexpected entity dimensions", diver)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void crushDamage(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 19));
        float before = target.getHealth();
        try {
            invoke(diver, "performCrush");
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not invoke crush: " + exception, diver);
            return;
        }
        if (!check(helper, target.getHealth() < before, "Crush did not damage its target", target)
                || !check(helper, target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                        "Crush did not apply slowness", target)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void chainProjectileAttachesWithoutExecuting(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 7));
        float before = target.getHealth();
        AtomicBoolean sawHook = new AtomicBoolean();
        AtomicBoolean sawChain = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (!helper.getLevel().getEntitiesOfClass(HarpoonEntity.class,
                    diver.getBoundingBox().inflate(40.0D)).isEmpty()) {
                sawHook.set(true);
            }
            if (diver.getChainTarget() == target) {
                sawChain.set(true);
            }
        });
        try {
            invoke(diver, "performHarpoon", new Class<?>[]{LivingEntity.class}, target);
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not invoke chain hook: " + exception, diver);
            return;
        }
        helper.succeedWhen(() -> {
            if (!sawHook.get()) {
                helper.fail("No physical chain hook was spawned", diver);
            }
            if (!sawChain.get()) {
                helper.fail("The hook did not attach a chain", diver);
            }
            float damage = before - target.getHealth();
            if (!target.isAlive() || damage <= 0.0F || damage > BrassDiverEntity.CHAIN_DAMAGE + 0.01F) {
                helper.fail("Chain damage was lethal or greater than " + BrassDiverEntity.CHAIN_DAMAGE, target);
            }
            if (target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || target.hasEffect(MobEffects.WEAKNESS)) {
                helper.fail("The chain retained the old arrow debuffs", target);
            }
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void chainCannotExecuteWeakenedTarget(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 7));
        target.setHealth(1.0F);
        try {
            invoke(diver, "performHarpoon", new Class<?>[]{LivingEntity.class}, target);
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not invoke chain hook: " + exception, diver);
            return;
        }
        helper.succeedWhen(() -> {
            if (diver.getChainTarget() != target) {
                helper.fail("The weakened target was not hooked", diver);
            }
            if (!target.isAlive() || target.getHealth() < 1.0F) {
                helper.fail("The chain executed a weakened target", target);
            }
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void chainPullsTargetAndReleases(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 9));
        double initialDistance = diver.distanceTo(target);
        if (!check(helper, diver.attachChain(target), "Could not attach the test chain", diver)) {
            return;
        }
        AtomicBoolean pulled = new AtomicBoolean();
        AtomicBoolean releasedNearDiver = new AtomicBoolean();
        helper.onEachTick(() -> {
            double distance = diver.distanceTo(target);
            if (diver.isChaining() && distance < initialDistance - 1.0D) {
                pulled.set(true);
            }
            if (pulled.get() && !diver.isChaining() && distance <= 3.4D) {
                releasedNearDiver.set(true);
            }
        });
        helper.runAtTickTime(75, () -> {
            if (!check(helper, pulled.get(), "The chain never pulled its target closer", target)
                    || !check(helper, releasedNearDiver.get(), "The chain did not release near the diver", target)
                    || !check(helper, target.isAlive(), "The pull killed its target", target)) {
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void chainTimesOut(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 5));
        if (!check(helper, diver.attachChain(target), "Could not attach the timeout chain", diver)) {
            return;
        }
        Vec3 lockedPosition = target.position();
        helper.onEachTick(() -> {
            if (diver.isChaining()) {
                target.setPos(lockedPosition.x, lockedPosition.y, lockedPosition.z);
            }
        });
        helper.runAtTickTime(BrassDiverEntity.CHAIN_DURATION_TICKS + 5, () -> {
            if (!check(helper, !diver.isChaining(), "The chain did not time out", diver)
                    || !check(helper, target.isAlive(), "The timeout killed its target", target)) {
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void chainFirstPullLiftsTarget(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 9));
        if (!check(helper, diver.attachChain(target), "Could not attach the impulse test chain", diver)) {
            return;
        }
        try {
            invoke(diver, "tickChain");
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not tick the impulse chain: " + exception, diver);
            return;
        }
        if (!check(helper, target.getDeltaMovement().y >= 0.08D,
                "The first pull did not add the upward impulse", target)
                || !check(helper, target.hurtMarked, "The pull did not mark the target for motion sync", target)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void chainBreaksBeyondTwentyTwoBlocks(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 9));
        if (!check(helper, diver.attachChain(target), "Could not attach the distance test chain", diver)) {
            return;
        }
        target.setPos(diver.getX(), diver.getY(), diver.getZ() + BrassDiverEntity.CHAIN_BREAK_DISTANCE + 1.0D);
        try {
            invoke(diver, "tickChain");
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not tick the distance chain: " + exception, diver);
            return;
        }
        if (!check(helper, !diver.isChaining(), "The chain did not break beyond 22 blocks", diver)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void chainBreaksOnPlayerMelee(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 9));
        if (!check(helper, diver.attachChain(target), "Could not attach the melee test chain", diver)) {
            return;
        }
        Player player = helper.makeMockPlayer();
        if (!check(helper, diver.hurt(DamageSource.playerAttack(player), 1.0F),
                "The test player melee hit did not land", diver)
                || !check(helper, !diver.isChaining(), "Player melee did not break the chain", diver)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void chainWaitsTenTicksForLostLineOfSight(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 9));
        if (!check(helper, diver.attachChain(target), "Could not attach the LOS test chain", diver)) {
            return;
        }
        for (int x = 16; x <= 18; x++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(x, y, 13), Blocks.STONE);
            }
        }
        try {
            for (int i = 0; i < 10; i++) {
                invoke(diver, "tickChain");
                if (!check(helper, diver.isChaining(),
                        "The chain broke before the LOS grace period elapsed at tick " + i, diver)) {
                    return;
                }
            }
            invoke(diver, "tickChain");
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not tick the LOS chain: " + exception, diver);
            return;
        }
        if (!check(helper, !diver.isChaining(), "The chain ignored sustained solid-block occlusion", diver)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void chainReleaseStartsCrush(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawn(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 14));
        try {
            setInt(diver, "globalCooldown", 10000);
            setInt(diver, "crushCooldown", 10000);
            setInt(diver, "harpoonCooldown", 10000);
            setInt(diver, "burstCooldown", 10000);
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not configure the forced CRUSH test: " + exception, diver);
            return;
        }
        diver.setTarget(target);
        if (!check(helper, diver.attachChain(target), "Could not attach the CRUSH release chain", diver)) {
            return;
        }
        target.setPos(diver.getX(), diver.getY(), diver.getZ() + 2.7D);
        try {
            invoke(diver, "tickChain");
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not release the CRUSH chain: " + exception, diver);
            return;
        }
        helper.runAtTickTime(2, () -> {
            if (!check(helper, diver.getAttackType() == BrassDiverEntity.AttackType.CRUSH,
                    "Release at 2.8 blocks did not immediately start CRUSH", diver)) {
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void walkCycleUsesDistance(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        try {
            Method advance = BrassDiverEntity.class.getDeclaredMethod(
                    "advanceWalkCycle", double.class, boolean.class
            );
            advance.setAccessible(true);
            int first = (Integer) advance.invoke(diver, BrassDiverEntity.STEP_DISTANCE / 2.0D, true);
            float halfPhase = diver.getWalkPhase(1.0F);
            int second = (Integer) advance.invoke(diver, BrassDiverEntity.STEP_DISTANCE / 2.0D, true);
            float oneStepPhase = diver.getWalkPhase(1.0F);
            int third = (Integer) advance.invoke(diver, BrassDiverEntity.STEP_DISTANCE / 2.0D, true);
            third += (Integer) advance.invoke(diver, BrassDiverEntity.STEP_DISTANCE / 2.0D, true);
            float twoStepPhase = diver.getWalkPhase(1.0F);
            float stoppedPhase = twoStepPhase;
            int stoppedSteps = 0;
            for (int i = 0; i < 20; i++) {
                stoppedSteps += (Integer) advance.invoke(diver, 0.0D, true);
            }

            if (!check(helper, first == 0 && second == 1 && third == 1,
                    "Footfalls do not occur at STEP_DISTANCE boundaries", diver)
                    || !check(helper, Math.abs(halfPhase - Math.PI / 2.0D) < 1.0E-5D
                            && Math.abs(oneStepPhase - Math.PI) < 1.0E-5D
                            && Math.abs(twoStepPhase - Math.PI * 2.0D) < 1.0E-5D,
                            "Walk phase does not match travelled distance", diver)
                    || !check(helper, stoppedSteps == 0 && diver.getWalkPhase(1.0F) == stoppedPhase,
                            "Walk phase or footsteps advanced without movement", diver)) {
                return;
            }
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not exercise walk cycle: " + exception, diver);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void pressureBurstDamage(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 19));
        float before = target.getHealth();
        try {
            invoke(diver, "performPressureBurst");
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not invoke pressure burst: " + exception, diver);
            return;
        }
        if (!check(helper, target.getHealth() < before, "Pressure burst did not damage its target", target)
                || !check(helper, target.hasEffect(MobEffects.WEAKNESS),
                        "Pressure burst did not apply weakness", target)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void combatGoalUsesCrush(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawn(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 19));
        float before = target.getHealth();
        AtomicBoolean sawCrush = new AtomicBoolean();
        try {
            setInt(diver, "globalCooldown", 0);
            setInt(diver, "crushCooldown", 0);
            setInt(diver, "harpoonCooldown", 10000);
            setInt(diver, "burstCooldown", 10000);
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not configure combat cooldowns: " + exception, diver);
            return;
        }
        diver.setTarget(target);
        helper.onEachTick(() -> {
            if (diver.getAttackType() == BrassDiverEntity.AttackType.CRUSH) {
                sawCrush.set(true);
            }
        });
        helper.succeedWhen(() -> {
            if (!sawCrush.get()) {
                helper.fail("The combat goal never started CRUSH", diver);
            }
            if (target.getHealth() >= before) {
                helper.fail("The combat goal did not land CRUSH", target);
            }
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void playerKillLoot(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        ResourceLocation lootId = new ResourceLocation(BrassDiverMod.MOD_ID, "entities/brass_diver");
        if (!check(helper, lootId.equals(diver.getLootTable()), "Entity loot table ID is not linked", diver)) {
            return;
        }
        LootTable table = helper.getLevel().getServer().getLootTables().get(lootId);
        if (!check(helper, table != LootTable.EMPTY, "Brass Diver loot table was not loaded", diver)) {
            return;
        }

        Player player = helper.makeMockPlayer();
        List<ItemStack> playerDrops = table.getRandomItems(lootContext(helper, diver,
                DamageSource.playerAttack(player), player));
        List<ItemStack> nonPlayerDrops = table.getRandomItems(lootContext(helper, diver,
                DamageSource.GENERIC, null));
        int copper = count(playerDrops, Items.COPPER_INGOT);
        int crystals = count(playerDrops, Items.PRISMARINE_CRYSTALS);
        if (!check(helper, copper >= 2 && copper <= 5,
                "Expected 2-5 copper ingots, got " + copper, diver)
                || !check(helper, crystals >= 1 && crystals <= 3,
                        "Expected 1-3 prismarine crystals, got " + crystals, diver)
                || !check(helper, nonPlayerDrops.isEmpty(),
                        "killed_by_player loot dropped without a player", diver)) {
            return;
        }
        helper.succeed();
    }

    private static LootContext lootContext(GameTestHelper helper, BrassDiverEntity diver,
                                           DamageSource source, Player player) {
        return new LootContext.Builder(helper.getLevel())
                .withOptionalRandomSeed(123456789L)
                .withParameter(LootContextParams.ORIGIN, diver.position())
                .withParameter(LootContextParams.THIS_ENTITY, diver)
                .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withOptionalParameter(LootContextParams.KILLER_ENTITY, source.getEntity())
                .withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, source.getDirectEntity())
                .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .create(LootContextParamSets.ENTITY);
    }

    private static int count(List<ItemStack> stacks, Item item) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static IronGolem target(GameTestHelper helper, BlockPos pos) {
        IronGolem target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, pos);
        // 1.19.2 clamps MAX_HEALTH to 1024; 1000 is enough for every attack check.
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        target.setHealth(1000.0F);
        return target;
    }

    private static boolean check(GameTestHelper helper, boolean condition, String message, Entity entity) {
        if (!condition) {
            helper.fail(message, entity);
            return false;
        }
        return true;
    }

    private static void invoke(BrassDiverEntity diver, String name) throws ReflectiveOperationException {
        invoke(diver, name, new Class<?>[0]);
    }

    private static void invoke(BrassDiverEntity diver, String name, Class<?>[] types, Object... args)
            throws ReflectiveOperationException {
        Method method = BrassDiverEntity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        method.invoke(diver, args);
    }

    private static void setInt(BrassDiverEntity diver, String name, int value) throws ReflectiveOperationException {
        Field field = BrassDiverEntity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setInt(diver, value);
    }

    private BrassDiverGameTests() {
    }
}

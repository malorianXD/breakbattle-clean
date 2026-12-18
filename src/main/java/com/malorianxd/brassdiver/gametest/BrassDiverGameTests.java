package com.malorianxd.brassdiver.gametest;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.entity.HarpoonEntity;
import com.malorianxd.brassdiver.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** Server-side checks which exercise the real entity and projectile code in a level. */
@GameTestHolder(BrassDiverMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrassDiverGameTests {
    private static final String TEMPLATE = "brassdiver_test";
    private static final BlockPos DIVER_POS = new BlockPos(17, 1, 17);

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void attributesAndDimensions(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        if (!check(helper, diver.getMaxHealth() == 300.0F, "Expected 300 max health", diver)
                || !check(helper, diver.getAttributeValue(Attributes.ATTACK_DAMAGE) == 32.0D,
                        "Expected 32 attack damage", diver)
                || !check(helper, diver.getBbWidth() == 1.35F && diver.getBbHeight() == 3.85F,
                        "Unexpected entity dimensions", diver)) {
            return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void crushDamage(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 1, 19));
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
    public static void harpoonProjectile(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 1, 7));
        float before = target.getHealth();
        AtomicBoolean sawHarpoon = new AtomicBoolean();
        System.out.println("BRASSDIVER_DEBUG harpoon start diver=" + diver.position()
                + " yaw=" + diver.getYRot() + " target=" + target.position()
                + " targetHealth=" + target.getHealth() + " targetBB=" + target.getBoundingBox());
        for (int y = 0; y < 4; y++) {
            BlockPos relative = new BlockPos(17, y, 7);
            System.out.println("BRASSDIVER_DEBUG floor relative=" + relative
                    + " absolute=" + helper.absolutePos(relative)
                    + " block=" + helper.getLevel().getBlockState(helper.absolutePos(relative)));
        }
        helper.onEachTick(() -> {
            java.util.List<HarpoonEntity> harpoons = helper.getLevel().getEntitiesOfClass(HarpoonEntity.class,
                    diver.getBoundingBox().inflate(40.0D));
            if (!harpoons.isEmpty()) {
                sawHarpoon.set(true);
            }
            if (helper.getTick() <= 20L || helper.getTick() % 20L == 0L) {
                System.out.println("BRASSDIVER_DEBUG tick=" + helper.getTick()
                        + " harpoons=" + harpoons.size()
                        + " arrow=" + (harpoons.isEmpty() ? "none" : harpoons.get(0).position()
                                + " delta=" + harpoons.get(0).getDeltaMovement())
                        + " target=" + target.position() + " health=" + target.getHealth());
                if (helper.getTick() <= 8L && !harpoons.isEmpty()) {
                    HarpoonEntity arrow = harpoons.get(0);
                    System.out.println("BRASSDIVER_DEBUG collision arrowBB=" + arrow.getBoundingBox()
                            + " arrowBlock=" + helper.getLevel().getBlockState(arrow.blockPosition())
                            + " targetBB=" + target.getBoundingBox()
                            + " targetBlock=" + helper.getLevel().getBlockState(target.blockPosition()));
                }
            }
        });
        try {
            invoke(diver, "performHarpoon", new Class<?>[]{LivingEntity.class}, target);
        } catch (ReflectiveOperationException exception) {
            helper.fail("Could not invoke harpoon: " + exception, diver);
            return;
        }
        helper.succeedWhen(() -> {
            if (!sawHarpoon.get()) {
                helper.fail("No physical harpoon entity was spawned", diver);
            }
            if (target.getHealth() >= before) {
                helper.fail("Harpoon did not damage its target", target);
            }
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void pressureBurstDamage(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 1, 19));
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
        IronGolem target = target(helper, new BlockPos(17, 1, 19));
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

    private static IronGolem target(GameTestHelper helper, BlockPos pos) {
        IronGolem target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, pos);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(10000.0D);
        target.setHealth(10000.0F);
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

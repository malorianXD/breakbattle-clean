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
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Server-side checks which exercise the real entity and projectile code in a level. */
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
    public static void harpoonProjectile(GameTestHelper helper) {
        BrassDiverEntity diver = helper.spawnWithNoFreeWill(ModEntities.BRASS_DIVER.get(), DIVER_POS);
        IronGolem target = target(helper, new BlockPos(17, 2, 7));
        float before = target.getHealth();
        AtomicBoolean sawHarpoon = new AtomicBoolean();
        helper.onEachTick(() -> {
            if (!helper.getLevel().getEntitiesOfClass(HarpoonEntity.class,
                    diver.getBoundingBox().inflate(40.0D)).isEmpty()) {
                sawHarpoon.set(true);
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

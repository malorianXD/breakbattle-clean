package com.malorianxd.breakbattle.item;

import com.malorianxd.breakbattle.battle.BattleSession;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BoomboxItem extends Item {
    public BoomboxItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target == player || !(target instanceof Player || target instanceof Villager)
                || player.distanceToSqr(target) > 25.0) return InteractionResult.PASS;
        if (!player.level.isClientSide && player instanceof ServerPlayer starter) BattleSession.start(starter, target);
        return InteractionResult.sidedSuccess(player.level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer starter)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        LivingEntity target = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(player.blockPosition()).inflate(5.0),
                        entity -> entity != player && entity.isAlive() && (entity instanceof Player || entity instanceof Villager))
                .stream()
                .filter(entity -> entity.distanceToSqr(player) <= 25.0)
                .filter(entity -> {
                    Vec3 toward = entity.getBoundingBox().getCenter().subtract(eye).normalize();
                    return look.dot(toward) > 0.55;
                })
                .min((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)))
                .orElse(null);
        if (target != null) BattleSession.start(starter, target);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}

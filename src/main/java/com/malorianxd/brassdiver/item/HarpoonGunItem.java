package com.malorianxd.brassdiver.item;

import com.malorianxd.brassdiver.entity.PlayerHarpoonEntity;
import com.malorianxd.brassdiver.registry.ModEntities;
import com.malorianxd.brassdiver.registry.ModSounds;
import com.malorianxd.brassdiver.util.ChainRenderMath;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Player-operated winch gun with a real projectile, entity tether and block grapple. */
public final class HarpoonGunItem extends Item {
    public static final int COOLDOWN_TICKS = 40;
    public static final float SHOT_SPEED = 1.8F;

    public HarpoonGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                // Use only a vanilla enum value: Forge's extensible ArmPose
                // ordinals can overflow vanilla/Oculus array-backed pose code.
                return hand == InteractionHand.MAIN_HAND
                        ? HumanoidModel.ArmPose.CROSSBOW_HOLD : null;
            }
        });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide) {
            Vec3 view = player.getViewVector(1.0F);
            Vec3 origin = ChainRenderMath.getPlayerHarpoonStartWorld(player, 1.0F);
            PlayerHarpoonEntity harpoon = new PlayerHarpoonEntity(
                    ModEntities.PLAYER_HARPOON.get(), player, level, origin
            );
            harpoon.shoot(view.x, view.y, view.z, SHOT_SPEED, 0.0F);
            if (!level.addFreshEntity(harpoon)) {
                return InteractionResultHolder.fail(stack);
            }

            stack.hurtAndBreak(1, player, owner -> owner.broadcastBreakEvent(hand));
            level.playSound(null, player.blockPosition(), ModSounds.HARPOON.get(),
                    SoundSource.PLAYERS, 1.1F, 0.82F);
        }

        // Vanilla cooldown prediction needs both sides; durability and the
        // authoritative projectile above remain server-only.
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        if (level.isClientSide) {
            player.swing(hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

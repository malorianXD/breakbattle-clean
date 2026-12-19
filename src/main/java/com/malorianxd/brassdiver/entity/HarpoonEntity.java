package com.malorianxd.brassdiver.entity;

import com.malorianxd.brassdiver.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.network.NetworkHooks;

/** A heavy, barbed projectile fired by the diver's right-arm launcher. */
public class HarpoonEntity extends AbstractArrow {
    public HarpoonEntity(EntityType<HarpoonEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
        this.setSoundEvent(ModSounds.HARPOON_HIT.get());
    }

    public HarpoonEntity(EntityType<HarpoonEntity> type, LivingEntity owner, Level level) {
        super(type, owner, level);
        this.pickup = Pickup.DISALLOWED;
        this.setBaseDamage(24.0D);
        this.setSoundEvent(ModSounds.HARPOON_HIT.get());
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        Entity hitEntity = hitResult.getEntity();
        // AbstractArrow plays the configured HARPOON_HIT once instead of the
        // default arrow sound. Adding another playSound here would double it.
        super.onHitEntity(hitResult);
        if (!this.level.isClientSide && hitEntity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) hitEntity;
            if (living.isAlive()) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 1), this.getOwner());
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 75, 0), this.getOwner());
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide && this.tickCount % 3 == 0) {
            this.level.addParticle(ParticleTypes.BUBBLE,
                    this.getX(), this.getY(), this.getZ(),
                    0.0D, 0.025D, 0.0D);
        }
        if (!this.level.isClientSide && this.tickCount > 160) {
            this.discard();
        }
    }
}

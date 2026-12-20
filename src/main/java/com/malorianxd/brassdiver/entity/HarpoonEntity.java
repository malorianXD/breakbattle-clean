package com.malorianxd.brassdiver.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * The hook at the end of the diver's chain. The legacy class/registry name is
 * kept for save compatibility; this is intentionally not an AbstractArrow.
 */
public class HarpoonEntity extends Projectile {
    private static final int MAX_FLIGHT_TICKS = 90;

    public HarpoonEntity(EntityType<HarpoonEntity> type, Level level) {
        super(type, level);
    }

    public HarpoonEntity(EntityType<HarpoonEntity> type, LivingEntity owner, Level level) {
        super(type, level);
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData() {
        // The owner remains server-side; the diver synchronizes the hook ID.
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (this.getOwner() instanceof BrassDiverEntity && entity instanceof BrassDiverEntity) {
            return false;
        }
        return super.canHitEntity(entity)
                && entity instanceof LivingEntity
                && entity != this.getOwner()
                && entity.isAlive()
                && !entity.isSpectator();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level.isClientSide && this.tickCount > MAX_FLIGHT_TICKS) {
            this.breakHook();
            return;
        }

        Vec3 velocity = this.getDeltaMovement();
        Vec3 start = this.position();
        Vec3 end = start.add(velocity);

        if (!this.level.isClientSide) {
            BlockHitResult blockHit = this.level.clip(new ClipContext(
                    start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this
            ));
            Vec3 collisionEnd = blockHit.getType() == HitResult.Type.MISS
                    ? end : blockHit.getLocation();
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    this.level,
                    this,
                    start,
                    collisionEnd,
                    this.getBoundingBox().expandTowards(velocity).inflate(0.3D),
                    this::canHitEntity
            );

            if (entityHit != null) {
                this.setPos(entityHit.getLocation().x, entityHit.getLocation().y, entityHit.getLocation().z);
                this.hitLivingEntity(entityHit.getEntity());
                return;
            }
            if (blockHit.getType() != HitResult.Type.MISS) {
                this.setPos(blockHit.getLocation().x, blockHit.getLocation().y, blockHit.getLocation().z);
                this.breakHook();
                return;
            }
        }

        this.setPos(end.x, end.y, end.z);
        double inertia = this.isInWater() ? 0.82D : 0.985D;
        Vec3 nextVelocity = velocity.scale(inertia);
        if (!this.isNoGravity()) {
            nextVelocity = nextVelocity.add(0.0D, -0.025D, 0.0D);
        }
        this.setDeltaMovement(nextVelocity);
        this.updateRotation();

        if (this.level.isClientSide && this.tickCount % 2 == 0) {
            this.level.addParticle(ParticleTypes.BUBBLE,
                    this.getX(), this.getY(), this.getZ(),
                    0.0D, 0.025D, 0.0D);
        }
    }

    private void hitLivingEntity(Entity entity) {
        if (!(this.getOwner() instanceof BrassDiverEntity) || !(entity instanceof LivingEntity)) {
            this.breakHook();
            return;
        }
        BrassDiverEntity diver = (BrassDiverEntity) this.getOwner();
        LivingEntity target = (LivingEntity) entity;
        if (target instanceof BrassDiverEntity) {
            this.breakHook();
            return;
        }

        // Full physical damage goes through the normal hurt/armor path. A
        // weakened target can therefore be killed; no health floor or execution
        // safeguard is applied before the vanilla damage calculation.
        target.hurt(DamageSource.indirectMobAttack(this, diver).setProjectile(),
                diver.getHarpoonDamage());
        diver.clearChainProjectile(this);
        if (diver.isPostKillDespawning() || !target.isAlive()) {
            this.discard();
            return;
        }
        diver.attachChain(target);
        this.discard();
    }

    private void breakHook() {
        if (!this.level.isClientSide && this.getOwner() instanceof BrassDiverEntity) {
            BrassDiverEntity diver = (BrassDiverEntity) this.getOwner();
            diver.clearChainProjectile(this);
        }
        this.discard();
    }
}

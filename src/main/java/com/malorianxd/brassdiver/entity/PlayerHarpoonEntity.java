package com.malorianxd.brassdiver.entity;

import com.malorianxd.brassdiver.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/** Server-authoritative projectile fired by the player's harpoon gun. */
public final class PlayerHarpoonEntity extends Projectile {
    public static final float DAMAGE = 8.0F;
    public static final double MAX_RANGE = 32.0D;
    public static final int MAX_FLIGHT_TICKS = 18;
    public static final int ENTITY_PULL_TICKS = 12;
    public static final int BLOCK_PULL_TICKS = 20;
    public static final double ENTITY_PULL_SPEED = 1.15D;
    public static final double ENTITY_PULL_INITIAL_SPEED = 1.45D;
    public static final double BLOCK_PULL_SPEED = 1.05D;
    private static final double MAX_TETHER_RANGE = 40.0D;
    private static final double RELEASE_RANGE = 2.0D;
    private static final int NO_ENTITY_ID = -1;

    private static final EntityDataAccessor<Integer> DATA_OWNER_ID =
            SynchedEntityData.defineId(PlayerHarpoonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(PlayerHarpoonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET_ID =
            SynchedEntityData.defineId(PlayerHarpoonEntity.class, EntityDataSerializers.INT);

    @Nullable
    private Vec3 shotOrigin;
    @Nullable
    private BlockPos anchorPos;
    @Nullable
    private Vec3 pullAnchor;
    private int stateTicks;

    public PlayerHarpoonEntity(EntityType<PlayerHarpoonEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public PlayerHarpoonEntity(EntityType<PlayerHarpoonEntity> type, Player owner,
                               Level level, Vec3 origin) {
        this(type, level);
        this.setOwner(owner);
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        this.shotOrigin = origin;
        this.setPos(origin.x, origin.y, origin.z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER_ID, NO_ENTITY_ID);
        this.entityData.define(DATA_STATE, HarpoonState.FLYING.id);
        this.entityData.define(DATA_TARGET_ID, NO_ENTITY_ID);
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity)
                && entity instanceof LivingEntity
                && entity != this.getOwner()
                && entity.isAlive()
                && !entity.isSpectator();
    }

    @Nullable
    public Player getPlayerOwner() {
        Entity owner = this.getOwner();
        if (owner instanceof Player) {
            return (Player) owner;
        }
        int ownerId = this.entityData.get(DATA_OWNER_ID);
        Entity syncedOwner = ownerId >= 0 ? this.level.getEntity(ownerId) : null;
        return syncedOwner instanceof Player ? (Player) syncedOwner : null;
    }

    public HarpoonState getState() {
        return HarpoonState.byId(this.entityData.get(DATA_STATE));
    }

    public boolean isAttached() {
        return this.getState() != HarpoonState.FLYING;
    }

    @Nullable
    public LivingEntity getAttachedTarget() {
        int targetId = this.entityData.get(DATA_TARGET_ID);
        Entity target = targetId >= 0 ? this.level.getEntity(targetId) : null;
        return target instanceof LivingEntity ? (LivingEntity) target : null;
    }

    /** The renderer follows the real target chest, or this entity at a block anchor. */
    public Entity getChainEndpoint() {
        LivingEntity target = this.getAttachedTarget();
        return this.getState() == HarpoonState.ENTITY && target != null ? target : this;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level.isClientSide && this.entityData.get(DATA_OWNER_ID) < 0
                && this.getOwner() != null) {
            this.entityData.set(DATA_OWNER_ID, this.getOwner().getId());
        }

        if (this.getState() != HarpoonState.FLYING) {
            if (!this.level.isClientSide) {
                this.tickAttached();
            }
            return;
        }

        Vec3 velocity = this.getDeltaMovement();
        Vec3 start = this.position();
        Vec3 end = start.add(velocity);
        if (!this.level.isClientSide) {
            Player owner = this.getPlayerOwner();
            if (owner == null || !owner.isAlive() || owner.isSpectator()
                    || this.tickCount > MAX_FLIGHT_TICKS
                    || (this.shotOrigin != null
                    && start.distanceToSqr(this.shotOrigin) > MAX_RANGE * MAX_RANGE)) {
                this.discard();
                return;
            }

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
                    this.getBoundingBox().expandTowards(velocity).inflate(0.35D),
                    this::canHitEntity
            );

            if (entityHit != null) {
                this.setPos(entityHit.getLocation().x, entityHit.getLocation().y, entityHit.getLocation().z);
                this.hitLivingEntity(entityHit.getEntity());
                return;
            }
            if (blockHit.getType() != HitResult.Type.MISS) {
                this.setPos(blockHit.getLocation().x, blockHit.getLocation().y, blockHit.getLocation().z);
                this.hitBlock(blockHit);
                return;
            }
        }

        // Both sides predict flight; the server alone decides every collision.
        this.setPos(end.x, end.y, end.z);
        this.updateRotation();
    }

    private void hitLivingEntity(Entity entity) {
        Player owner = this.getPlayerOwner();
        if (owner == null || !(entity instanceof LivingEntity)) {
            this.discard();
            return;
        }
        LivingEntity target = (LivingEntity) entity;
        boolean damaged = target.hurt(DamageSource.playerAttack(owner).setProjectile(), DAMAGE);
        if (!damaged || !target.isAlive()) {
            this.discard();
            return;
        }

        this.entityData.set(DATA_TARGET_ID, target.getId());
        this.entityData.set(DATA_STATE, HarpoonState.ENTITY.id);
        this.stateTicks = 0;
        this.setDeltaMovement(Vec3.ZERO);
        this.moveToTarget(target);
        this.applyEntityPull(owner, target, true);
        this.playImpactSound(target.blockPosition());
        this.spawnImpactParticles(target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ());
    }

    private void hitBlock(BlockHitResult hit) {
        Player owner = this.getPlayerOwner();
        BlockPos pos = hit.getBlockPos();
        BlockState state = this.level.getBlockState(pos);
        if (owner == null || !state.isSolidRender(this.level, pos)) {
            this.discard();
            return;
        }

        this.anchorPos = pos;
        Vec3 normal = new Vec3(
                hit.getDirection().getNormal().getX(),
                hit.getDirection().getNormal().getY(),
                hit.getDirection().getNormal().getZ()
        );
        // Keep the visible hook on the impact face, but pull toward a point
        // just outside it so the player is not dragged into the solid block.
        this.pullAnchor = hit.getLocation().add(normal.scale(0.35D));
        this.entityData.set(DATA_TARGET_ID, NO_ENTITY_ID);
        this.entityData.set(DATA_STATE, HarpoonState.BLOCK.id);
        this.stateTicks = 0;
        this.setDeltaMovement(Vec3.ZERO);
        this.applyBlockPull(owner);
        this.playImpactSound(pos);
        this.spawnImpactParticles(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
    }

    private void tickAttached() {
        Player owner = this.getPlayerOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator()) {
            this.discard();
            return;
        }
        this.stateTicks++;

        if (this.getState() == HarpoonState.ENTITY) {
            LivingEntity target = this.getAttachedTarget();
            if (target == null || !target.isAlive() || target == owner
                    || this.stateTicks > ENTITY_PULL_TICKS
                    || owner.distanceToSqr(target) > MAX_TETHER_RANGE * MAX_TETHER_RANGE) {
                this.discard();
                return;
            }
            this.moveToTarget(target);
            if (owner.distanceTo(target) <= RELEASE_RANGE) {
                this.discard();
                return;
            }
            this.applyEntityPull(owner, target, false);
            return;
        }

        if (this.getState() == HarpoonState.BLOCK) {
            if (this.anchorPos == null || this.pullAnchor == null
                    || this.stateTicks > BLOCK_PULL_TICKS
                    || !this.level.getBlockState(this.anchorPos).isSolidRender(this.level, this.anchorPos)
                    || owner.distanceToSqr(this.pullAnchor) > MAX_TETHER_RANGE * MAX_TETHER_RANGE) {
                this.discard();
                return;
            }
            Vec3 center = owner.position().add(0.0D, owner.getBbHeight() * 0.5D, 0.0D);
            if (center.distanceTo(this.pullAnchor) <= RELEASE_RANGE) {
                owner.setDeltaMovement(owner.getDeltaMovement().scale(0.45D));
                syncImpulse(owner);
                this.discard();
                return;
            }
            this.applyBlockPull(owner);
        }
    }

    private void moveToTarget(LivingEntity target) {
        this.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.65D, target.getZ());
    }

    private void applyEntityPull(Player owner, LivingEntity target, boolean initial) {
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 shooter = owner.position().add(0.0D, owner.getEyeHeight() * 0.65D, 0.0D);
        Vec3 offset = shooter.subtract(targetCenter);
        Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
        if (horizontal.lengthSqr() < 1.0E-8D) {
            horizontal = new Vec3(owner.getViewVector(1.0F).x, 0.0D, owner.getViewVector(1.0F).z);
        }
        if (horizontal.lengthSqr() < 1.0E-8D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }
        horizontal = horizontal.normalize();
        double speed = initial ? ENTITY_PULL_INITIAL_SPEED : ENTITY_PULL_SPEED;
        double lift = initial ? 0.38D : Mth.clamp(offset.y * 0.12D + 0.20D, 0.18D, 0.48D);
        target.setDeltaMovement(horizontal.x * speed, lift, horizontal.z * speed);
        syncImpulse(target);
    }

    private void applyBlockPull(Player owner) {
        if (this.pullAnchor == null) {
            return;
        }
        Vec3 center = owner.position().add(0.0D, owner.getBbHeight() * 0.5D, 0.0D);
        Vec3 offset = this.pullAnchor.subtract(center);
        double distance = offset.length();
        if (distance < 1.0E-6D) {
            return;
        }
        double speed = Math.min(BLOCK_PULL_SPEED, Math.max(0.35D, distance * 0.28D));
        Vec3 motion = offset.scale(speed / distance);
        owner.setDeltaMovement(
                motion.x,
                Mth.clamp(motion.y + 0.10D, -0.65D, 0.85D),
                motion.z
        );
        syncImpulse(owner);
    }

    private static void syncImpulse(LivingEntity entity) {
        entity.hurtMarked = true;
        entity.hasImpulse = true;
        entity.fallDistance = 0.0F;
        if (entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer) entity;
            player.connection.send(new ClientboundSetEntityMotionPacket(entity));
        }
    }

    private void playImpactSound(BlockPos pos) {
        this.level.playSound(null, pos, ModSounds.HARPOON_HIT.get(),
                SoundSource.PLAYERS, 0.95F, 1.08F);
        this.level.playSound(null, pos, ModSounds.CHAIN_STRAIN.get(),
                SoundSource.PLAYERS, 0.72F, 0.88F);
    }

    private void spawnImpactParticles(double x, double y, double z) {
        if (this.level instanceof ServerLevel) {
            ServerLevel level = (ServerLevel) this.level;
            level.sendParticles(ParticleTypes.CRIT, x, y, z,
                    10, 0.16D, 0.16D, 0.16D, 0.08D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z,
                    4, 0.12D, 0.12D, 0.12D, 0.06D);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GunState", this.entityData.get(DATA_STATE));
        LivingEntity target = this.getAttachedTarget();
        if (target != null) {
            // Numeric entity IDs are not stable across a server restart.
            tag.putUUID("GunTargetUUID", target.getUUID());
        }
        tag.putInt("GunStateTicks", this.stateTicks);
        if (this.shotOrigin != null) {
            tag.putDouble("GunOriginX", this.shotOrigin.x);
            tag.putDouble("GunOriginY", this.shotOrigin.y);
            tag.putDouble("GunOriginZ", this.shotOrigin.z);
        }
        if (this.anchorPos != null) {
            tag.putLong("GunAnchorPos", this.anchorPos.asLong());
        }
        if (this.pullAnchor != null) {
            tag.putDouble("GunPullAnchorX", this.pullAnchor.x);
            tag.putDouble("GunPullAnchorY", this.pullAnchor.y);
            tag.putDouble("GunPullAnchorZ", this.pullAnchor.z);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_STATE, tag.getInt("GunState"));
        this.entityData.set(DATA_TARGET_ID, NO_ENTITY_ID);
        if (tag.hasUUID("GunTargetUUID") && this.level instanceof ServerLevel) {
            Entity target = ((ServerLevel) this.level).getEntity(tag.getUUID("GunTargetUUID"));
            if (target instanceof LivingEntity) {
                this.entityData.set(DATA_TARGET_ID, target.getId());
            }
        }
        this.stateTicks = tag.getInt("GunStateTicks");
        if (tag.contains("GunOriginX") && tag.contains("GunOriginY") && tag.contains("GunOriginZ")) {
            this.shotOrigin = new Vec3(
                    tag.getDouble("GunOriginX"), tag.getDouble("GunOriginY"), tag.getDouble("GunOriginZ"));
        }
        if (tag.contains("GunAnchorPos")) {
            this.anchorPos = BlockPos.of(tag.getLong("GunAnchorPos"));
        }
        if (tag.contains("GunPullAnchorX") && tag.contains("GunPullAnchorY") && tag.contains("GunPullAnchorZ")) {
            this.pullAnchor = new Vec3(
                    tag.getDouble("GunPullAnchorX"),
                    tag.getDouble("GunPullAnchorY"),
                    tag.getDouble("GunPullAnchorZ"));
        }
        Entity owner = this.getOwner();
        if (owner != null) {
            this.entityData.set(DATA_OWNER_ID, owner.getId());
        }
    }

    public enum HarpoonState {
        FLYING(0),
        ENTITY(1),
        BLOCK(2);

        private final int id;

        HarpoonState(int id) {
            this.id = id;
        }

        public static HarpoonState byId(int id) {
            for (HarpoonState state : values()) {
                if (state.id == id) {
                    return state;
                }
            }
            return FLYING;
        }
    }
}

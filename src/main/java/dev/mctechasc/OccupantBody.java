package dev.mctechasc;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** The standing figure at the controls. Its equipment is for display; the visit owns the stacks. */
final class OccupantBody extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(OccupantBody.class, EntityDataSerializers.OPTIONAL_UUID);

    OccupantBody(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
    }

    void standInFor(ServerPlayer player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        setYHeadRot(player.getYRot());
        setYBodyRot(player.getYRot());
        setCustomName(player.getName());
        setCustomNameVisible(true);
        setLeftHanded(player.getMainArm() == HumanoidArm.LEFT);
        showEquipment(player);
    }

    void showEquipment(ServerPlayer player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot != EquipmentSlot.BODY) {
                setItemSlot(slot, player.getItemBySlot(slot).copy());
                setDropChance(slot, 0);
            }
        }
    }

    @Nullable
    UUID ownerId() {
        return entityData.get(OWNER).orElse(null);
    }

    @Nullable
    private ServerPlayer occupant() {
        if (!(level() instanceof ServerLevel base) || ownerId() == null || isRemoved()) {
            return null;
        }
        ServerPlayer player = base.getServer().getPlayerList().getPlayer(ownerId());
        CompoundTag visit = player == null ? null : Visits.data(player);
        return visit != null && visit.hasUUID("body") && getUUID().equals(visit.getUUID("body")) ? player : null;
    }

    static void addZombieTarget(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity().getType() == EntityType.ZOMBIE
                && event.getEntity() instanceof Zombie zombie) {
            zombie.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(zombie, OccupantBody.class, true));
        }
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        ServerPlayer player = occupant();
        return player != null && player.canBeSeenAsEnemy() && super.canBeSeenAsEnemy();
    }

    @Override
    protected InteractionResult mobInteract(Player observer, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer occupant = occupant();
        if (occupant == null || observer == occupant) {
            return InteractionResult.PASS;
        }
        Visits.leave(occupant);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        entityData.get(OWNER).ifPresent(owner -> tag.putUUID("Owner", owner));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : Optional.empty());
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel base && ownerId() != null) {
            ServerPlayer owner = base.getServer().getPlayerList().getPlayer(ownerId());
            if (owner != null) {
                CompoundTag visit = Visits.data(owner);
                if (visit == null || !visit.hasUUID("body") || !getUUID().equals(visit.getUUID("body"))) {
                    discard();
                }
            }
        }
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        ServerPlayer player = occupant();
        return player != null && amount > 0 && BodyHit.apply(this, player, source, amount);
    }
}

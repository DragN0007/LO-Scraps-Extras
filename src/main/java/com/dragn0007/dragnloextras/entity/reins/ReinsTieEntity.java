package com.dragn0007.dragnloextras.entity.reins;

import com.dragn0007.dragnloextras.entity.SEEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ReinsTieEntity extends Entity {

    public static final double KNOT_WIDTH = 6.0 / 16.0 * 0.5;
    public static final double KNOT_HEIGHT = 8.0 / 16.0 * 0.5;

    private BlockPos attachedTo = BlockPos.ZERO;
    private Direction face = Direction.UP;

    public ReinsTieEntity(EntityType<? extends ReinsTieEntity> type, Level level) {
        super(type, level);
    }

    //create knot on face of block
    public static ReinsTieEntity place(Level level, BlockPos blockPos, Direction face, Vec3 hit) {
        ReinsTieEntity tie = new ReinsTieEntity(SEEntityTypes.REINS_TIE.get(), level);
        tie.attachedTo = blockPos.immutable();
        tie.face = face;

        Vec3 pos = hit;
        if (face != Direction.UP) {
            // on a wall
            Vec3 out = Vec3.atLowerCornerOf(face.getNormal()).scale(KNOT_WIDTH / 2.0);
            pos = pos.add(out).subtract(0, KNOT_HEIGHT / 2.0, 0);
        }
        tie.setPos(pos);
        level.addFreshEntity(tie);
        return tie;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.tickCount % 20 != 0) return;
        boolean surfaceOk = this.level().getBlockState(attachedTo).isFaceSturdy(this.level(), attachedTo, face);
        boolean anyTied = !getTiedMobs().isEmpty();

        if (!surfaceOk || (!anyTied && this.tickCount > 200)) {
            this.playSound(SoundEvents.LEASH_KNOT_BREAK, 0.5F, 1.0F);
            this.discard();
        }
    }

    private List<Mob> getTiedMobs() {
        return this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(12.0),
                mob -> mob.getLeashHolder() == this);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) return InteractionResult.SUCCESS;

        boolean tookAny = false;
        for (Mob mob : getTiedMobs()) {
            if (mob instanceof AbstractHorse horse && player.getUUID().equals(horse.getOwnerUUID())) {
                mob.setLeashedTo(player, true);
                tookAny = true;
            }
        }
        if (tookAny) {
            this.playSound(SoundEvents.LEASH_KNOT_PLACE, 0.5F, 1.0F);
            if (getTiedMobs().isEmpty()) this.discard();
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt (DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        if (!this.level().isClientSide && this.isAlive()) {
            this.playSound(SoundEvents.LEASH_KNOT_BREAK, 0.5F, 1.0F);
            this.discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public Vec3 getRopeHoldPosition(float partialTick) {
        return this.getPosition(partialTick).add(0, KNOT_HEIGHT / 2.0, 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("AttachedTo", NbtUtils.writeBlockPos(attachedTo));
        tag.putByte("Face", (byte) face.get3DDataValue());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        attachedTo = NbtUtils.readBlockPos(tag.getCompound("AttachedTo"));
        face = Direction.from3DDataValue(tag.getByte("Face"));
    }
}

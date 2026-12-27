package com.dragn0007.dragnloextras.mixin;


import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.capabilities.HalterCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.entity.reins.ReinsTieEntity;
import com.dragn0007.dragnloextras.network.SyncReinsPacket;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.IPregnancyHolder;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(AbstractOMount.class)
public abstract class AbstractOMountMixin extends AbstractChestedHorse implements IHungerHolder, IPregnancyHolder, IReinsHolder {
    @Shadow(remap = false) public abstract boolean isGroundTied();
    @Shadow public abstract boolean isFemale();
    @Shadow public abstract boolean isMale();

    @Shadow public abstract boolean isSaddled();

    @Shadow
    public abstract boolean isSaddle(ItemStack itemStack);

    public AbstractOMountMixin(EntityType<? extends AbstractOMountMixin> entityType, Level level) {
        super(entityType, level);
    }

    @Unique public boolean hungry = false;
    @Unique public boolean isHungry() {return this.hungry;}
    @Unique public void setHungry(boolean hungry) {this.hungry = hungry;}
    @Unique public int livestockOverhaulScraps$hungryTick;

    @Unique public boolean pregnant = false;
    @Unique public boolean isPregnant() {return this.pregnant;}
    @Unique public void setPregnant(boolean pregnant) {this.pregnant = pregnant;}
    @Unique public int livestockOverhaulScraps$pregnantTick;
    @Unique public void setPregnantTick(int pregnantTick) {}

    @Unique
    private int scrapsExtras$waterTicks = 0;
    @Unique private boolean scrapsExtras$heldByReins = false;
    @Unique @Nullable
    private UUID scrapsExtras$pendingHolder = null;
    @Unique private double scrapsExtras$lastHolderX = Double.NaN;
    @Unique private double scrapsExtras$lastHolderZ = Double.NaN;
    @Unique private double scrapsExtras$leadVelX = 0;
    @Unique private double scrapsExtras$leadVelZ = 0;
    @Unique private float scrapsExtras$leadHeading = Float.NaN;
    @Unique private boolean scrapsExtras$leadResting = false;
    @Unique private double scrapsExtras$leadSpeed = 0;
    @Unique private boolean scrapsExtras$leadGoingAround = false;


    // swimmin'
    @Override
    public void travel (Vec3 vec3) {
        boolean swimming = this.isInWater() && !this.onGround() && ScrapsExtrasCommonConfig.SWIMMING.get();

        if (!this.isInWater()) {
            scrapsExtras$waterTicks = 0;
        }

        if (swimming && this.isVehicle()) {
            scrapsExtras$waterTicks++;

            double waterLevel = this.getFluidHeight(FluidTags.WATER);
            Vec3 movement = this.getDeltaMovement();

            double targetDepth = 1.15;
            double error = waterLevel - targetDepth;
            double push = Mth.clamp(error * 0.08, -0.04, 0.04);

            double damping = scrapsExtras$waterTicks < 20 ? 0.9 : 0.5;
            double vy = movement.y * damping + push;

            boolean pushingForward = this.getControllingPassenger() instanceof Player rider && rider.zza > 0;
            if (this.horizontalCollision && pushingForward) {
                vy = 0.3;
            }

            this.setDeltaMovement(movement.x, vy, movement.z);
        } else if (swimming && this.horizontalCollision && (this.isLeashed() || !this.getNavigation().isDone())) {
            Vec3 movement = this.getDeltaMovement();
            this.setDeltaMovement(movement.x, 0.3, movement.z);
        }

        super.travel(vec3);
    }

    @Override
    public double getFluidJumpThreshold() {
        return ScrapsExtrasCommonConfig.SWIMMING.get() ? 1.1D : super.getFluidJumpThreshold();
    }

    // reins / halter lead rope

    @Override
    public void dropLeash(boolean broadcast, boolean dropItem) {
        if (scrapsExtras$heldByReins && !this.level().isClientSide) {
            scrapsExtras$setHeldByReins(false);
            this.clearRestriction();
            dropItem = false;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 0.5F, 1.0F);
        }
        super.dropLeash(broadcast, dropItem);
    }

    @Override
    public boolean scrapsExtras$isHeldByReins() {
        return scrapsExtras$heldByReins;
    }

    @Override
    public void scrapsExtras$setHeldByReins(boolean held) {
        scrapsExtras$heldByReins = held;
        if (!this.level().isClientSide) {
            SyncReinsPacket.syncToTracking(this, held);
        }
    }

    @Unique
    private boolean scrapsExtras$hasHalter() {
        return this.getCapability(SECapabilities.HALTER_CAPABILITY)
                .map(HalterCapabilityInterface::hasHalter)
                .orElse(false);
    }

    @Override
    public boolean scrapsExtras$canTakeReins(Player player) {
        boolean config = ScrapsExtrasCommonConfig.REINS.get();
        boolean sneaking = player.isShiftKeyDown();
        boolean emptyHand = player.getMainHandItem().isEmpty();
        boolean saddled = this.isSaddled() || scrapsExtras$hasHalter();   // saddle (reins) or halter (lead rope)
        boolean tamed = this.isTamed();
        boolean notRidden = !this.isVehicle();
        boolean adult = !this.isBaby();
        boolean owner = this.level().isClientSide || player.getUUID().equals(this.getOwnerUUID());
        boolean leashOk = !this.isLeashed()
                || (scrapsExtras$heldByReins && (this.getLeashHolder() == player || !(this.getLeashHolder() instanceof Player)));

        return config && sneaking && emptyHand && saddled && tamed && notRidden && adult && owner && leashOk;
    }

    @Override
    public void scrapsExtras$toggleReins(Player player) {
        if (this.level().isClientSide || !scrapsExtras$canTakeReins(player)) return;
        if (!player.getUUID().equals(this.getOwnerUUID())) {
            player.displayClientMessage(Component.literal("This isn't your mount."), true);
            return;
        }

        if (this.isLeashed() && this.getLeashHolder() == player) {
            this.dropLeash(true, false);
        } else {
            scrapsExtras$setHeldByReins(true);
            this.setLeashedTo(player, true);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 0.5F, 1.0F);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    public void scrapsExtras$reinsTick(CallbackInfo ci) {
        if (!this.level().isClientSide && scrapsExtras$heldByReins) {
            if (!this.isLeashed()) {
                if (scrapsExtras$pendingHolder == null) {
                    scrapsExtras$setHeldByReins(false);
                }
            } else if (!(this.isSaddled() || scrapsExtras$hasHalter()) || this.isVehicle()) {
                this.dropLeash(true, false);
            }
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void scrapsExtras$saveReins(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("SEHeldByReins", scrapsExtras$heldByReins);
        if (!scrapsExtras$heldByReins) return;

        Entity holder = this.getLeashHolder();
        if (holder instanceof Player || holder instanceof ReinsTieEntity) {
            tag.remove("Leash");
            tag.putUUID("SEReinsHolder", holder.getUUID());
        } else if (holder == null && scrapsExtras$pendingHolder != null) {
            tag.putUUID("SEReinsHolder", scrapsExtras$pendingHolder);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void scrapsExtras$loadReins(CompoundTag tag, CallbackInfo ci) {
        scrapsExtras$heldByReins = tag.getBoolean("SEHeldByReins");
        scrapsExtras$pendingHolder = tag.hasUUID("SEReinsHolder") ? tag.getUUID("SEReinsHolder") : null;
    }

    @Override
    protected void tickLeash() {
        // just loaded: reconnect to the saved player or knot first
        if (scrapsExtras$pendingHolder != null) {
            scrapsExtras$restoreReins();
            return;
        }

        Entity holder = this.getLeashHolder();
        if (!scrapsExtras$heldByReins || holder == null) {
            // not held by the reins: reset, and let vanilla handle normal leads and reloading
            scrapsExtras$lastHolderX = Double.NaN;
            scrapsExtras$leadHeading = Float.NaN;
            scrapsExtras$leadResting = false;
            scrapsExtras$leadSpeed = 0;
            scrapsExtras$leadGoingAround = false;
            scrapsExtras$leadVelX = 0;
            scrapsExtras$leadVelZ = 0;
            super.tickLeash();
            return;
        }
        if (!this.isAlive() || !holder.isAlive() || holder.level() != this.level() || this.distanceTo(holder) > 10.0F) {
            this.dropLeash(true, false);
            return;
        }

        // tied to a knot or fence: stay within 3 blocks of it
        if (!(holder instanceof Player)) {
            this.restrictTo(holder.blockPosition(), 3);
            if (this.distanceTo(holder) > 3.0F) {
                this.getNavigation().moveTo(holder.getX(), holder.getY(), holder.getZ(), scrapsExtras$speedModifier(0.1));
            }
            return;
        }

        // don't stop to graze while being led
        if (this.isEating()) {
            this.setEating(false);
        }

        // tuning
        double behind = 1.0;     // horse's middle, blocks behind the player
        double side = 1.3;       // blocks to the player's right (negative = left)
        double lookAhead = 2.5;  // steer toward a point this far ahead of the spot while walking

        // player speed & direction
        if (Double.isNaN(scrapsExtras$lastHolderX)) {
            scrapsExtras$lastHolderX = holder.getX();
            scrapsExtras$lastHolderZ = holder.getZ();
        }
        double vx = holder.getX() - scrapsExtras$lastHolderX;
        double vz = holder.getZ() - scrapsExtras$lastHolderZ;
        scrapsExtras$lastHolderX = holder.getX();
        scrapsExtras$lastHolderZ = holder.getZ();
        scrapsExtras$leadVelX = scrapsExtras$leadVelX * 0.7 + vx * 0.3;
        scrapsExtras$leadVelZ = scrapsExtras$leadVelZ * 0.7 + vz * 0.3;
        double playerSpeed = Math.sqrt(scrapsExtras$leadVelX * scrapsExtras$leadVelX + scrapsExtras$leadVelZ * scrapsExtras$leadVelZ); // blocks per tick
        boolean playerMoving = playerSpeed > 0.03;

        // player heading
        if (Float.isNaN(scrapsExtras$leadHeading)) {
            scrapsExtras$leadHeading = holder.getYRot() * Mth.DEG_TO_RAD;
        }
        if (playerMoving) {
            float targetHeading = (float) Math.atan2(-scrapsExtras$leadVelX, scrapsExtras$leadVelZ);
            float diff = Mth.wrapDegrees((targetHeading - scrapsExtras$leadHeading) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            float maxTurn = 10.0F * Mth.DEG_TO_RAD;
            scrapsExtras$leadHeading += Mth.clamp(diff, -maxTurn, maxTurn);
        }
        float yaw = scrapsExtras$leadHeading;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));

        // stay on player's right side
        double lateral = (this.getX() - holder.getX()) * right.x + (this.getZ() - holder.getZ()) * right.z;
        if (scrapsExtras$leadGoingAround) {
            if (lateral > 0.2) {
                scrapsExtras$leadGoingAround = false;
            }
        } else if (lateral < -0.5) {
            scrapsExtras$leadGoingAround = true;
        }
        Vec3 spot = scrapsExtras$leadGoingAround
                ? holder.position().add(forward.scale(-(behind + 1.0))).add(right.scale(0.5))
                : holder.position().add(forward.scale(-behind)).add(right.scale(side));

        double dx = spot.x - this.getX();
        double dz = spot.z - this.getZ();
        double distToSpot = Math.sqrt(dx * dx + dz * dz);
        double behindBy = dx * forward.x + dz * forward.z;

        if (distToSpot > 5.0 || (this.horizontalCollision && distToSpot > 1.5)) {
            this.getNavigation().moveTo(spot.x, spot.y, spot.z, scrapsExtras$speedModifier(0.4));
            return;
        }
        this.getNavigation().stop();

        double correction = (playerMoving ? behindBy : distToSpot) * 0.08;

        // speed limits based on distance from player
        double walkSpeed = 0.13;
        double maxSpeed = playerMoving ? Math.max(walkSpeed, playerSpeed * 1.25) : walkSpeed;
        double target = Mth.clamp(playerSpeed + correction, 0.0, Math.min(maxSpeed, 0.45));

        // speed up gently but slow down immediately
        if (target > scrapsExtras$leadSpeed) {
            scrapsExtras$leadSpeed = Math.min(target, scrapsExtras$leadSpeed + 0.015);
        } else {
            scrapsExtras$leadSpeed = target;
        }
        double wanted = scrapsExtras$leadSpeed;

        // once resting / stopped, player must drift further before mount walks again
        double restDistance = scrapsExtras$leadResting ? 1.6 : 1.0;
        if ((!playerMoving && distToSpot < restDistance) || target < 0.03) {
            scrapsExtras$leadResting = true;
            scrapsExtras$leadSpeed = 0;
            boolean lookGoalRunning = this.goalSelector.getRunningGoals()
                    .anyMatch(goal -> goal.getFlags().contains(Goal.Flag.LOOK));
            if (!lookGoalRunning) {
                Vec3 ahead = this.position().add(forward.scale(5.0));
                this.getLookControl().setLookAt(ahead.x, this.getEyeY(), ahead.z);
            }
            return;
        }
        scrapsExtras$leadResting = false;

        // walk beside player smoothly
        Vec3 aim = (playerMoving && !scrapsExtras$leadGoingAround) ? spot.add(forward.scale(lookAhead)) : spot;
        this.getMoveControl().setWantedPosition(aim.x, spot.y, aim.z, scrapsExtras$speedModifier(wanted));
    }

    // turn off move goals while being led
    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        if (scrapsExtras$heldByReins && this.getLeashHolder() instanceof Player) {
            this.goalSelector.setControlFlag(Goal.Flag.MOVE, false);
        }
    }

    @Unique
    private void scrapsExtras$restoreReins() {
        if (!(this.level() instanceof ServerLevel server)) return;
        Entity holder = server.getEntity(scrapsExtras$pendingHolder);
        if (holder != null && holder.isAlive()) {
            scrapsExtras$pendingHolder = null;
            this.setLeashedTo(holder, true);
        } else if (this.tickCount > 200) {
            scrapsExtras$pendingHolder = null;
            scrapsExtras$setHeldByReins(false);
        }
    }

    @Unique
    private double scrapsExtras$speedModifier(double blocksPerTick) {
        double attribute = Math.max(0.05, this.getAttributeValue(Attributes.MOVEMENT_SPEED));
        return Math.sqrt(Math.max(0.0, blocksPerTick) / 1.6) / attribute;
    }

    // not ground-tied while a player leads it; tied to a knot it still ground-ties if saddled
    @Inject(method = "isGroundTied", at = @At("HEAD"), cancellable = true, remap = false)
    private void scrapsExtras$notTiedWhileLed(CallbackInfoReturnable<Boolean> cir) {
        if (scrapsExtras$heldByReins && this.getLeashHolder() instanceof Player) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void setBaby(boolean p_146756_) {
        this.setAge(p_146756_ ? -ScrapsExtrasCommonConfig.LARGE_GROWTH_TIME.get() : 0);
    }
}
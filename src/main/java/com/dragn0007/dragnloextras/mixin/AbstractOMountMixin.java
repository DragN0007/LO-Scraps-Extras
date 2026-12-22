package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.network.SyncReinsPacket;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.IPregnancyHolder;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractOMount.class)
public abstract class AbstractOMountMixin extends AbstractChestedHorse implements IHungerHolder, IPregnancyHolder, IReinsHolder {
    @Shadow(remap = false) public abstract boolean isGroundTied();
    @Shadow public abstract boolean isFemale();
    @Shadow public abstract boolean isMale();

    @Shadow
    public abstract boolean isSaddled();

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

    @Unique private int scrapsExtras$waterTicks = 0;
    @Unique private boolean scrapsExtras$heldByReins = false;
    @Unique private double scrapsExtras$lastHolderX = Double.NaN;
    @Unique private double scrapsExtras$lastHolderZ = Double.NaN;
    @Unique private double scrapsExtras$leadVelX = 0;
    @Unique private double scrapsExtras$leadVelZ = 0;
    @Unique private float scrapsExtras$leadHeading = Float.NaN;

    @Override
    public void travel(Vec3 vec3) {
        boolean swimming = this.isInWater() && !this.onGround() && ScrapsExtrasCommonConfig.SWIMMING.get();

        if (!this.isInWater()) {
            scrapsExtras$waterTicks = 0;
        }

        if (swimming && this.isVehicle()) {
            scrapsExtras$waterTicks++;

            double waterLevel = this.getFluidHeight(FluidTags.WATER);
            Vec3 movement = this.getDeltaMovement();

            // smooth floating
            double targetDepth = 1.15;  // how deep the horse floats
            double error = waterLevel - targetDepth; // pos = horse too deep, neg = too high
            double push = Mth.clamp(error * 0.08, -0.04, 0.04); // push horse; little push when close to right depth, larger push further away

            // splash when entering water, stable after
            double damping = scrapsExtras$waterTicks < 20 ? 0.9 : 0.5;
            double vy = movement.y * damping + push;

            // climb out when against block and rider pushing forward
            boolean pushingForward = this.getControllingPassenger() instanceof Player rider && rider.zza > 0;
            if (this.horizontalCollision && pushingForward) {
                vy = 0.3;
            }

            this.setDeltaMovement(movement.x, vy, movement.z);
        } else if (swimming && this.horizontalCollision && (this.isLeashed() || !this.getNavigation().isDone())) { // let led or walking horse climb out too
            Vec3 movement = this.getDeltaMovement();
            this.setDeltaMovement(movement.x, 0.3, movement.z);
        }

        super.travel(vec3);
    }

    @Override
    public double getFluidJumpThreshold() { //make unridden mounts float in the water, instead of on top
        return ScrapsExtrasCommonConfig.SWIMMING.get() ? 1.1D : super.getFluidJumpThreshold();
    }

    // rein behaviour


    @Override
    public void dropLeash(boolean broadcast, boolean dropItem) {
        if (scrapsExtras$heldByReins && !this.level().isClientSide) {
            scrapsExtras$setHeldByReins(false);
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

    @Override
    public boolean scrapsExtras$canTakeReins(Player player) {
        boolean config = ScrapsExtrasCommonConfig.REINS.get();
        boolean sneaking = player.isShiftKeyDown();
        boolean emptyHand = player.getMainHandItem().isEmpty();
        boolean saddled = this.isSaddled();
        boolean tamed = this.isTamed();
        boolean notRidden = !this.isVehicle();
        boolean adult = !this.isBaby();
        boolean owner = this.level().isClientSide || player.getUUID().equals(this.getOwnerUUID());
        boolean leashOk = !this.isLeashed() || (scrapsExtras$heldByReins && this.getLeashHolder() == player);

        return config && sneaking && emptyHand && saddled && tamed && notRidden && adult && owner && leashOk;
    }

    @Override
    public void scrapsExtras$toggleReins(Player player) {
        if (this.level().isClientSide || !scrapsExtras$canTakeReins(player)) return;
        if (!player.getUUID().equals(this.getOwnerUUID())) {
            player.displayClientMessage(Component.literal("This isn't your mount."), true);
            return;
        }

        if (this.isLeashed()) {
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
                scrapsExtras$setHeldByReins(false);
            } else if (!this.isSaddled() || this.isVehicle()) {
                this.dropLeash(true,false);
            }
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void scrapsExtras$saveReins(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("SEHeldByReins", scrapsExtras$heldByReins);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void scrapsExtras$loadReins(CompoundTag tag, CallbackInfo ci) {
        scrapsExtras$heldByReins = tag.getBoolean("SEHeldByReins");
    }

    @Override
    protected void tickLeash() {
        Entity holder = this.getLeashHolder();
        if (!scrapsExtras$heldByReins || holder == null) {
            // not held by the reins: reset, and let vanilla handle normal leads and reloading
            scrapsExtras$lastHolderX = Double.NaN;
            scrapsExtras$leadHeading = Float.NaN;
            scrapsExtras$leadVelX = 0;
            scrapsExtras$leadVelZ = 0;
            super.tickLeash();
            return;
        }
        if (!this.isAlive() || !holder.isAlive() || holder.level() != this.level() || this.distanceTo(holder) > 10.0F) {
            this.dropLeash(true, false);
            return;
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
        if (playerMoving) {
            scrapsExtras$leadHeading = (float) Math.atan2(-scrapsExtras$leadVelX, scrapsExtras$leadVelZ);
        } else if (Float.isNaN(scrapsExtras$leadHeading)) {
            scrapsExtras$leadHeading = holder.getYRot() * Mth.DEG_TO_RAD;
        }
        float yaw = scrapsExtras$leadHeading;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 spot = holder.position().add(forward.scale(-behind)).add(right.scale(side));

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
        double wanted = Mth.clamp(playerSpeed + correction, 0.0, 0.45);

        if ((!playerMoving && distToSpot < 1.0) || wanted < 0.03) {
            Vec3 ahead = this.position().add(forward.scale(5.0));
            this.getLookControl().setLookAt(ahead.x, this.getEyeY(), ahead.z);
            return;
        }

        Vec3 aim = playerMoving ? spot.add(forward.scale(lookAhead)) : spot;
        this.getMoveControl().setWantedPosition(aim.x, spot.y, aim.z, scrapsExtras$speedModifier(wanted));
    }

    @Unique
    private double scrapsExtras$speedModifier(double blocksPerTick) {
        double attribute = Math.max(0.05, this.getAttributeValue(Attributes.MOVEMENT_SPEED));
        return Math.sqrt(Math.max(0.0, blocksPerTick) / 1.6) / attribute;
    }

        @Inject(method = "isGroundTied", at = @At("HEAD"), cancellable = true, remap = false)
    private void scrapsExtras$notTiedWhileLed(CallbackInfoReturnable<Boolean> cir) {
        if (scrapsExtras$heldByReins) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void setBaby(boolean p_146756_) {
        this.setAge(p_146756_ ? -ScrapsExtrasCommonConfig.LARGE_GROWTH_TIME.get() : 0);
    }
}

package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.util.LivestockOverhaulCommonConfig;
import com.dragn0007.dragnloextras.capabilities.*;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.FleeRainGoal;
import com.dragn0007.dragnloextras.entity.ai.SleepGoal;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.network.SyncImmunityPacket;
import com.dragn0007.dragnloextras.network.SyncTraitPacket;
import com.dragn0007.dragnloextras.util.*;
import com.dragn0007.dragnloextras.util.impls.ICareHolder;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.ISickModHolder;
import com.dragn0007.dragnloextras.util.impls.ITraitByBreedTypeHolder;
import com.dragn0007.dragnpets.entities.POEntityTypes;
import com.dragn0007.dragnpets.entities.ai.DogFollowPackLeaderGoal;
import com.dragn0007.dragnpets.entities.cat.OCat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;
import java.util.Random;

@Mixin(OCat.class)
public abstract class OCatMixin extends TamableAnimal implements DirtyCapabilityInterface, ITraitByBreedTypeHolder, IHungerHolder, ISickModHolder, ICareHolder {

    @Shadow(remap = false) public abstract int getVariant();
    @Shadow(remap = false) public abstract int getBreed();
    @Shadow(remap = false) public abstract boolean isWagging();

    @Shadow public abstract InteractionResult mobInteract(Player player, InteractionHand hand);

    // the shared care system: hunger, hygiene, sickness, spike collars (see PetCare and AnimalCare)
    @Unique private PetCare scrapsExtras$care;

    // created on first use, because registerGoals runs before this mixin's fields are set up
    @Unique
    private PetCare scrapsExtras$care() {
        if (scrapsExtras$care == null) scrapsExtras$care = new PetCare(this, PetCare.CAT);
        return scrapsExtras$care;
    }

    @Unique public AnimalCare scrapsExtras$getCare() {return scrapsExtras$care();}

    @Unique public boolean isHungry() {return scrapsExtras$care().hungry;}
    @Unique public void setHungry(boolean hungry) {scrapsExtras$care().hungry = hungry;}
    @Unique public int livestockOverhaulScraps$hungryTick() {return scrapsExtras$care().hungryTick;}
    @Unique public void setHungerTick(int hungryTick) {scrapsExtras$care().hungryTick = hungryTick;}
    @Unique public void setSickChanceMod(int sickChanceMod) {scrapsExtras$care().becomeSickChanceMod = sickChanceMod;}
    @Unique public void setSickChance(int sickChance) {scrapsExtras$care().becomeSickChance = sickChance;}

    public OCatMixin(EntityType<? extends OCatMixin> entityType, Level level) {
        super(entityType, level);
        this.setHungry(false);
    }

    @Override
    public void setBaby(boolean p_146756_) {
        this.setAge(p_146756_ ? -ScrapsExtrasCommonConfig.SMALL_GROWTH_TIME.get() : 0);
    }

    @Inject(method = "registerGoals", at = @At("HEAD"))
    public void registerGoals(CallbackInfo ci) {
        scrapsExtras$care().addGoals(this.goalSelector);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    protected void onTick(CallbackInfo ci) {
        scrapsExtras$care().tick(this.goalSelector);
    }

    @Inject(method = "hurt", at = @At("HEAD"))
    public void hurt(DamageSource damageSource, float dmg, CallbackInfoReturnable<Boolean> cir) {
        scrapsExtras$care().hurt(damageSource, dmg);
    }

    // care items (brush, kibble, heartworm medicine); anything else goes on to the pet's own right-click
    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    public void mobInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = scrapsExtras$care().interact(player, hand);
        if (result != null) cir.setReturnValue(result);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void addData(CompoundTag tag, CallbackInfo ci) {
        scrapsExtras$care().save(tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void readData(CompoundTag tag, CallbackInfo ci) {
        scrapsExtras$care().load(tag);
    }

    @Inject(method = "finalizeSpawn", at = @At("TAIL"))
    private void spawn(ServerLevelAccessor serverLevelAccessor, DifficultyInstance instance, MobSpawnType spawnType, SpawnGroupData data, CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> cir) {
        scrapsExtras$care().onSpawn();
    }

    @Inject(method = "predicate", at = @At("HEAD"), remap = false, cancellable = true)
    private <T extends GeoAnimatable> void predicate(AnimationState<T> tAnimationState, CallbackInfoReturnable<PlayState> cir) {
        double currentSpeed = this.getDeltaMovement().lengthSqr();
        double speedThreshold = 0.02;

        AnimationController<T> controller = tAnimationState.getController();

        SleepingCapabilityInterface sleepingCap = null;
        if (this.getCapability(SECapabilities.SLEEPING_CAPABILITY).isPresent()) {
            sleepingCap = this.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
        }

        if (tAnimationState.isMoving()) {
            if (currentSpeed > speedThreshold) {
                controller.setAnimation(RawAnimation.begin().then("run", Animation.LoopType.LOOP));
                controller.setAnimationSpeed(1.5);
            } else {
                controller.setAnimation(RawAnimation.begin().then("walk", Animation.LoopType.LOOP));
                controller.setAnimationSpeed(1.5);
            }
        } else {
            if (sleepingCap != null && sleepingCap.isSleeping()) {
                controller.setAnimation(RawAnimation.begin().then("sleep", Animation.LoopType.LOOP));
                controller.setAnimationSpeed(1.0);
            } else if (isInSittingPose()) {
                controller.setAnimation(RawAnimation.begin().then("sit", Animation.LoopType.LOOP));
                controller.setAnimationSpeed(1.0);
            } else if (this.isWagging()) {
                controller.setAnimation(RawAnimation.begin().then("flick_tail", Animation.LoopType.LOOP));
                controller.setAnimationSpeed(1.0);
            } else {
                controller.setAnimation(RawAnimation.begin().then("idle", Animation.LoopType.LOOP));
            }
        }
        cir.setReturnValue(PlayState.CONTINUE);
    }

    @Inject(method = "getBreedOffspring", at = @At("TAIL"))
    public void getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob, CallbackInfoReturnable<AgeableMob> cir) {
        // the baby LO's breeding made (this used to make a separate kitten that never went anywhere)
        if (!(cir.getReturnValue() instanceof OCat kitten) || !(ageableMob instanceof OCat partner)) return;
        ImmunityCapabilityInterface immunityCap = this.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface traitCap = this.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
        ImmunityCapabilityInterface partnerimmunityCap = partner.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface partnertraitCap = partner.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
        ImmunityCapabilityInterface kittenimmunityCap = kitten.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface kittentraitCap = kitten.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

        int traitChance = this.random.nextInt(100);
        int trait;
        if (traitChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
            trait = traitCap.getTrait();
            kittentraitCap.setTrait(trait);
            SyncTraitPacket.syncToTracking(kitten, trait);
        } else if (traitChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
            trait = partnertraitCap.getTrait();
            kittentraitCap.setTrait(trait);
            SyncTraitPacket.syncToTracking(kitten, trait);
        } else {
            trait = random.nextInt(Trait.values().length);
            kittentraitCap.setTrait(trait);
            SyncTraitPacket.syncToTracking(kitten, trait);
        }

        int immunityChance = this.random.nextInt(100);
        int immunity;
        if (immunityChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
            immunity = immunityCap.getImmunity();
            if (random.nextDouble() < 0.25) {
                kittenimmunityCap.setImmunity(immunity + random.nextInt(1,25));
                SyncImmunityPacket.syncToTracking(kitten, immunity);
            } else {
                kittenimmunityCap.setImmunity(immunity);
                SyncImmunityPacket.syncToTracking(kitten, immunity);
            }
        } else if (immunityChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
            immunity = partnerimmunityCap.getImmunity();
            if (random.nextDouble() < 0.25) {
                kittenimmunityCap.setImmunity(immunity + random.nextInt(1,25));
                SyncImmunityPacket.syncToTracking(kitten, immunity);
            } else {
                kittenimmunityCap.setImmunity(immunity);
                SyncImmunityPacket.syncToTracking(kitten, immunity);
            }
        } else {
            int baseImmunity = random.nextInt(1, 100);
            kittenimmunityCap.setImmunity(random.nextInt(baseImmunity));
            SyncImmunityPacket.syncToTracking(kitten, random.nextInt(baseImmunity));
        }

        // keep the baby's immunity between 1 and 100 (this used to clamp the parent's instead)
        if (kittenimmunityCap.getImmunity() > 100) {
            kittenimmunityCap.setImmunity(100);
        } else if (kittenimmunityCap.getImmunity() < 1) {
            kittenimmunityCap.setImmunity(1);
        }
        SyncImmunityPacket.syncToTracking(kitten, kittenimmunityCap.getImmunity());

        BabyTraitHelper.setTraitEffect(kitten);
        ((ISickModHolder) kitten).setSickChance(100 - kittenimmunityCap.getImmunity());

        // the baby has its immunity and trait now, so it doesn't roll new ones
        kitten.getPersistentData().putBoolean("loextras_initialized", true);
    }
}

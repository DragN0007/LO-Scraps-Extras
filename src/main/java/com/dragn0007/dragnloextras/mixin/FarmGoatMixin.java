package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.farm_goat.FarmGoat;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnlivestock.util.LivestockOverhaulCommonConfig;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.SleepingCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.FleeRainGoal;
import com.dragn0007.dragnloextras.entity.ai.SleepGoal;
import com.dragn0007.dragnloextras.util.LivestockCare;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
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

@Mixin(FarmGoat.class)
public abstract class FarmGoatMixin extends AbstractOMount implements IHungerHolder {

    @Shadow(remap = false) public abstract void registerGoals();
    @Shadow(remap = false) public abstract boolean isSheared();
    @Shadow(remap = false) public abstract void dropWoolByColorAndMarking();
    @Shadow(remap = false) public abstract boolean isExquisiteQuality();
    @Shadow(remap = false) public abstract boolean isFantasticQuality();
    @Shadow(remap = false) public abstract boolean isGreatQuality();

    @Unique
    public boolean hungry = false;
    @Unique public boolean isHungry() {
        return this.hungry;
    }
    @Unique public void setHungry(boolean hungry) {
        this.hungry = hungry;
    }

    public FarmGoatMixin(EntityType<? extends FarmGoatMixin> entityType, Level level) {
        super(entityType, level);
    }

    /**
     * @author who do you think
     * @reason cuz i can
     */
    @Overwrite
    public ResourceLocation getDefaultLootTable() {
        if (ScrapsExtrasCommonConfig.BUTCHERING.get()) {
            return BuiltInLootTables.EMPTY;
        } else if (ModList.get().isLoaded("tfc")) {
            return FarmGoat.TFC_LOOT_TABLE;
        } else if (LivestockOverhaulCommonConfig.USE_VANILLA_LOOT.get()) {
            return FarmGoat.VANILLA_LOOT_TABLE;
        } else {
            return FarmGoat.LOOT_TABLE;
        }
    }

    @Override
    public void setBaby(boolean p_146756_) {
        this.setAge(p_146756_ ? -ScrapsExtrasCommonConfig.MEDIUM_GROWTH_TIME.get() : 0);
    }

    @Inject(method = "registerGoals", at = @At("HEAD"))
    public void registerGoals(CallbackInfo ci) {
        LivestockCare.addGoals(this, this.goalSelector);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    protected void onTick(CallbackInfo ci) {
        LivestockCare.tickSleep(this, this.goalSelector);
    }

    @Override
    public boolean hurt(DamageSource damageSource, float dmg) {
        LivestockCare.hurt(this, damageSource, dmg);
        return super.hurt(damageSource, dmg);
    }

    @Inject(method = "predicate", at = @At("HEAD"), remap = false, cancellable = true)
    private <T extends GeoAnimatable> void predicate(AnimationState<T> tAnimationState, CallbackInfoReturnable<PlayState> cir) {
        double x = this.getX() - this.xo;
        double z = this.getZ() - this.zo;
        boolean isMoving = (x * x + z * z) > 0.0001;
        double currentSpeed = this.getDeltaMovement().lengthSqr();
        double speedThreshold = 0.02;

        AnimationController<T> controller = tAnimationState.getController();

        SleepingCapabilityInterface sleepingCap = null;
        if (this.getCapability(SECapabilities.SLEEPING_CAPABILITY).isPresent()) {
            sleepingCap = this.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
        }

        if (isMoving) {
            if (currentSpeed > speedThreshold) {
                controller.setAnimation(RawAnimation.begin().then("run", Animation.LoopType.LOOP));
            } else {
                controller.setAnimation(RawAnimation.begin().then("walk", Animation.LoopType.LOOP));
                controller.setAnimationSpeed(1.6);
            }
        } else {
            if (sleepingCap != null && sleepingCap.isSleeping()) {
                controller.setAnimation(RawAnimation.begin().then("sleep", Animation.LoopType.LOOP));
            } else {
                controller.setAnimation(RawAnimation.begin().then("idle", Animation.LoopType.LOOP));
            }
            controller.setAnimationSpeed(1.0);
        }
        cir.setReturnValue(PlayState.CONTINUE);
    }

    /**
     * @author
     * @reason
     */
    @Overwrite
    public void dropCustomDeathLoot(DamageSource p_33574_, int p_33575_, boolean p_33576_) {
        Item hide;
        if (!this.isSheared()) {
            this.dropWoolByColorAndMarking();

            if (!ScrapsExtrasCommonConfig.BUTCHERING.get()) {
                if (!this.isSheared()) {
                    if (ModList.get().isLoaded("tfc")) {
                        if (this.isExquisiteQuality()) {
                            hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "large_sheepskin_hide"));
                        } else if (this.isFantasticQuality()) {
                            hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "medium_sheepskin_hide"));
                        } else if (this.isGreatQuality()) {
                            hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "medium_sheepskin_hide"));
                        } else {
                            hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "small_sheepskin_hide"));
                        }
                        this.spawnAtLocation(new ItemStack(hide, 1), 0F);
                    }
                } else {
                    if (this.isExquisiteQuality()) {
                        hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "large_raw_hide"));
                    } else if (this.isFantasticQuality()) {
                        hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "medium_raw_hide"));
                    } else if (this.isGreatQuality()) {
                        hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "medium_raw_hide"));
                    } else {
                        hide = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tfc", "small_raw_hide"));
                    }
                    this.spawnAtLocation(new ItemStack(hide, 1), 0F);
                }
            }
        }

        if (!LivestockOverhaulCommonConfig.USE_VANILLA_LOOT.get() && !ModList.get().isLoaded("tfc") && !ScrapsExtrasCommonConfig.BUTCHERING.get()) {
            if (LivestockOverhaulCommonConfig.QUALITY.get()) {
                if (this.isExquisiteQuality()) {
                    this.spawnAtLocation(new ItemStack(Items.MUTTON, 3), 0F);
                    if (!this.isSheared()) {
                        this.dropWoolByColorAndMarking();
                    } else {
                        this.spawnAtLocation(new ItemStack(Items.LEATHER, 3), 0F);
                    }
                } else if (this.isFantasticQuality()) {
                    this.spawnAtLocation(new ItemStack(Items.MUTTON, 2), 0F);
                    if (!this.isSheared()) {
                        this.dropWoolByColorAndMarking();
                    } else {
                        this.spawnAtLocation(new ItemStack(Items.LEATHER, 2), 0F);
                    }
                } else if (this.isGreatQuality()) {
                    this.spawnAtLocation(new ItemStack(Items.MUTTON, 1), 0F);
                    if (!this.isSheared()) {
                        this.dropWoolByColorAndMarking();
                    } else {
                        this.spawnAtLocation(new ItemStack(Items.LEATHER, 1), 0F);
                    }
                }
            }
        }
    }

}

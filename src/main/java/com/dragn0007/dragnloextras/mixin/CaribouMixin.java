package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.EntityTypes;
import com.dragn0007.dragnlivestock.entities.caribou.Caribou;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnlivestock.util.LivestockOverhaulCommonConfig;
import com.dragn0007.dragnloextras.capabilities.DirtyCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.ImmunityCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.network.SyncImmunityPacket;
import com.dragn0007.dragnloextras.network.SyncTraitPacket;
import com.dragn0007.dragnloextras.util.AnimalCare;
import com.dragn0007.dragnloextras.util.BabyTraitHelper;
import com.dragn0007.dragnloextras.util.MountCare;
import com.dragn0007.dragnloextras.util.Trait;
import com.dragn0007.dragnloextras.util.impls.ICareHolder;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.ISickModHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;

import javax.annotation.Nullable;

@Mixin(Caribou.class)
public abstract class CaribouMixin extends AbstractOMount implements DirtyCapabilityInterface, IHungerHolder, ISickModHolder, ICareHolder {

    @Shadow
    @Nullable
    public abstract SpawnGroupData finalizeSpawn(ServerLevelAccessor serverLevelAccessor, DifficultyInstance instance, MobSpawnType spawnType, @org.jetbrains.annotations.Nullable SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag);

    @Shadow
    public abstract void registerGoals();

    @Unique
    private MountCare scrapsExtras$care;

    @Unique
    private MountCare scrapsExtras$care() {
        if (scrapsExtras$care == null) scrapsExtras$care = new MountCare(this, MountCare.CARIBOU);
        return scrapsExtras$care;
    }

    @Unique
    public AnimalCare scrapsExtras$getCare() {
        return scrapsExtras$care();
    }

    @Unique
    public boolean isHungry() {
        return scrapsExtras$care().hungry;
    }

    @Unique
    public void setHungry(boolean hungry) {
        scrapsExtras$care().hungry = hungry;
    }

    @Unique
    public int livestockOverhaulScraps$hungryTick() {
        return scrapsExtras$care().hungryTick;
    }

    @Unique
    public void setHungerTick(int hungryTick) {
        scrapsExtras$care().hungryTick = hungryTick;
    }

    @Unique
    public void setSickChanceMod(int sickChanceMod) {
        scrapsExtras$care().becomeSickChanceMod = sickChanceMod;
    }

    @Unique
    public void setSickChance(int sickChance) {
        scrapsExtras$care().becomeSickChance = sickChance;
    }

    public CaribouMixin(EntityType<? extends CaribouMixin> entityType, Level level) {
        super(entityType, level);
        this.setHungry(false);
    }

    /**
     * @author who do you think
     * @reason cuz i can
     */
    @Overwrite
    public ResourceLocation getDefaultLootTable() {
        return MountCare.lootTable(Caribou.TFC_LOOT_TABLE, Caribou.VANILLA_LOOT_TABLE, Caribou.LOOT_TABLE);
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

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        InteractionResult result = scrapsExtras$care().interact(player, hand);
        if (result != null) return result;

        // shift + shears: clear hair flowers and take off the chest
        ItemStack stack = player.getItemInHand(hand);
        scrapsExtras$care().shear(player, stack);
        if (!this.level().isClientSide && stack.is(Items.SHEARS) && player.isShiftKeyDown() && this.hasChest() && this.isOwnedBy(player)) {
            this.dropEquipment();
            this.inventory.removeAllItems();
            this.setChest(false);
            this.playChestEquipsSound();
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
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

    @Inject(method = "registerControllers", at = @At("TAIL"), remap = false)
    public void registerControllersTail(AnimatableManager.ControllerRegistrar controllers, CallbackInfo ci) {
        Caribou self = (Caribou) (Object) this;
        controllers.add(new AnimationController<>(self, "swimController", 2, state -> MountCare.swimAnimation(this, state)));
        controllers.add(new AnimationController<>(self, "sleepController", 2, state -> MountCare.sleepAnimation(this, state)));
        // plays once MountCare.GRAZE_ANIMATION_READY is true
        controllers.add(new AnimationController<>(self, "grazeController", 2, state -> MountCare.grazeAnimation(this, state)));
    }

    @Inject(method = "canMate", at = @At("HEAD"), cancellable = true)
    public void canMate(Animal animal, CallbackInfoReturnable<Boolean> cir) {
        if (this.isHungry()) cir.setReturnValue(false);
    }

    @Inject(method = "getBreedOffspring", at = @At("TAIL"))
    public void getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob, CallbackInfoReturnable<AgeableMob> cir) {
        Caribou calf;
        Caribou partner = (Caribou) ageableMob;
        calf = EntityTypes.CARIBOU_ENTITY.get().create(serverLevel);
        ImmunityCapabilityInterface immunityCap = this.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface traitCap = this.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
        ImmunityCapabilityInterface partnerimmunityCap = partner.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface partnertraitCap = partner.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
        ImmunityCapabilityInterface calfimmunityCap = calf.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface calftraitCap = calf.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

        int traitChance = this.random.nextInt(100);
        int trait;
        if (traitChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
            trait = traitCap.getTrait();
            calftraitCap.setTrait(trait);
            SyncTraitPacket.syncToTracking(calf, trait);
        } else if (traitChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
            trait = partnertraitCap.getTrait();
            calftraitCap.setTrait(trait);
            SyncTraitPacket.syncToTracking(calf, trait);
        } else {
            trait = random.nextInt(Trait.values().length);
            calftraitCap.setTrait(trait);
            SyncTraitPacket.syncToTracking(calf, trait);
        }

        int immunityChance = this.random.nextInt(100);
        int immunity;
        if (immunityChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
            immunity = immunityCap.getImmunity();
            if (random.nextDouble() < 0.25) {
                calfimmunityCap.setImmunity(immunity + random.nextInt(1, 25));
                SyncImmunityPacket.syncToTracking(calf, immunity);
            } else {
                calfimmunityCap.setImmunity(immunity);
                SyncImmunityPacket.syncToTracking(calf, immunity);
            }
        } else if (immunityChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
            immunity = partnerimmunityCap.getImmunity();
            if (random.nextDouble() < 0.25) {
                calfimmunityCap.setImmunity(immunity + random.nextInt(1, 25));
                SyncImmunityPacket.syncToTracking(calf, immunity);
            } else {
                calfimmunityCap.setImmunity(immunity);
                SyncImmunityPacket.syncToTracking(calf, immunity);
            }
        } else {
            int baseImmunity = random.nextInt(1, 100);
            calfimmunityCap.setImmunity(random.nextInt(baseImmunity));
            SyncImmunityPacket.syncToTracking(calf, random.nextInt(baseImmunity));
        }

        BabyTraitHelper.setTraitEffect(calf);
        ((ISickModHolder) calf).setSickChance(100 - calfimmunityCap.getImmunity());
        if (immunityCap.getImmunity() > 100) {
            immunityCap.setImmunity(100);
            SyncImmunityPacket.syncToTracking(this, 100);
        } else if (immunityCap.getImmunity() < 1) {
            immunityCap.setImmunity(1);
            SyncImmunityPacket.syncToTracking(this, 1);
        }

        CompoundTag nbt = this.getPersistentData();
        nbt.putBoolean("loextras_initialized", true);
    }
}

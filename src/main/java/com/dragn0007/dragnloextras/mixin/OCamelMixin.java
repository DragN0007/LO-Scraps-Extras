package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.EntityTypes;
import com.dragn0007.dragnlivestock.entities.camel.CamelBreeds;
import com.dragn0007.dragnlivestock.entities.camel.OCamel;
import com.dragn0007.dragnlivestock.entities.camel.OCamelBodyLayer;
import com.dragn0007.dragnlivestock.entities.camel.OCamelModel;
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
import com.dragn0007.dragnloextras.util.impls.ICareHolder;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.ISickModHolder;
import com.dragn0007.dragnloextras.util.impls.ITraitByBreedTypeHolder;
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

@Mixin(OCamel.class)
public abstract class OCamelMixin extends AbstractOMount implements DirtyCapabilityInterface, IHungerHolder, ISickModHolder, ICareHolder {

    @Shadow
    @Nullable
    public abstract SpawnGroupData finalizeSpawn(ServerLevelAccessor serverLevelAccessor, DifficultyInstance instance, MobSpawnType spawnType, @org.jetbrains.annotations.Nullable SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag);

    @Shadow
    public abstract void registerGoals();

    @Unique
    private MountCare scrapsExtras$care;

    @Unique
    private MountCare scrapsExtras$care() {
        if (scrapsExtras$care == null) scrapsExtras$care = new MountCare(this, MountCare.CAMEL);
        return scrapsExtras$care;
    }

    @Unique public AnimalCare scrapsExtras$getCare() {return scrapsExtras$care();}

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

    public OCamelMixin(EntityType<? extends OCamelMixin> entityType, Level level) {
        super(entityType, level);
        this.setHungry(false);
    }

    /**
     * @author who do you think
     * @reason cuz i can
     */
    @Overwrite
    public ResourceLocation getDefaultLootTable() {
        return MountCare.lootTable(OCamel.TFC_LOOT_TABLE, OCamel.VANILLA_LOOT_TABLE, OCamel.LOOT_TABLE);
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
        OCamel self = (OCamel) (Object) this;
        controllers.add(new AnimationController<>(self, "swimController", 2, state -> MountCare.swimAnimation(this, state)));
        controllers.add(new AnimationController<>(self, "sleepController", 2, state -> MountCare.sleepAnimation(this, state)));
        controllers.add(new AnimationController<>(self, "grazeController", 2, state -> MountCare.grazeAnimation(this, state)));
    }

    @Inject(method = "canMate", at = @At("HEAD"), cancellable = true)
    public void canMate(Animal animal, CallbackInfoReturnable<Boolean> cir) {
        if (this.isHungry()) cir.setReturnValue(false);
    }

    /**
     * @author DragN0007
     * @reason why are you asking me this on my own fucking code. i hate robots
     */
    @Overwrite
    public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        OCamel calf = (OCamel) ageableMob;

        if (ageableMob instanceof OCamel) {
            OCamel partnerCamel = (OCamel) ageableMob;
            calf = EntityTypes.O_CAMEL_ENTITY.get().create(serverLevel);
            ImmunityCapabilityInterface immunityCap = this.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface traitCap = this.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface partnerimmunityCap = partnerCamel.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface calfimmunityCap = calf.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partnerCamel.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface calftraitCap = calf.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            int i = this.random.nextInt(100);
            int variant;
            if (i < ((100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get()) / 2)) {
                variant = this.getVariant();
            } else if (i < (100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get())) {
                variant = partnerCamel.getVariant();
            } else {
                variant = this.random.nextInt(OCamelModel.Variant.values().length);
            }

            int j = this.random.nextInt(100);
            int overlay;
            if (j < ((100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get()) / 2)) {
                overlay = this.getOverlayVariant();
            } else if (j < (100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get())) {
                overlay = partnerCamel.getOverlayVariant();
            } else {
                overlay = this.random.nextInt(OCamelBodyLayer.Marking.values().length);
            }

            int breedChance = this.random.nextInt(100);
            int breed;
            if (breedChance < ((100 - LivestockOverhaulCommonConfig.BREED_CHANCE.get()) / 2)) {
                breed = this.getBreed();
            } else if (breedChance < (100 - LivestockOverhaulCommonConfig.BREED_CHANCE.get())) {
                breed = partnerCamel.getBreed();
            } else {
                breed = this.random.nextInt(CamelBreeds.values().length);
            }
            partnerCamel.setBreed(breed);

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
                ((ITraitByBreedTypeHolder) calf).setTraitByBreedType();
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

            calf.setVariant(variant);
            calf.setOverlayVariant(overlay);
            calf.setGender(random.nextInt(Gender.values().length));
            calf.setBreed(breed);
        }

        CompoundTag nbt = this.getPersistentData();
        nbt.putBoolean("loextras_initialized", true);
        return calf;
    }
}

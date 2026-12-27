package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.EntityTypes;
import com.dragn0007.dragnlivestock.entities.donkey.ODonkey;
import com.dragn0007.dragnlivestock.entities.horse.HorseBreeds;
import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnlivestock.entities.horse.OHorseModel;
import com.dragn0007.dragnlivestock.entities.unicorn.Unicorn;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnlivestock.entities.util.marking_layer.EquineEyeColorOverlay;
import com.dragn0007.dragnlivestock.entities.util.marking_layer.EquineMarkingOverlay;
import com.dragn0007.dragnlivestock.items.LOItems;
import com.dragn0007.dragnlivestock.util.LivestockOverhaulCommonConfig;
import com.dragn0007.dragnloextras.capabilities.DirtyCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.ImmunityCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.network.SyncImmunityPacket;
import com.dragn0007.dragnloextras.network.SyncTraitPacket;
import com.dragn0007.dragnloextras.util.BabyTraitHelper;
import com.dragn0007.dragnloextras.util.MountCare;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.Trait;
import com.dragn0007.dragnloextras.util.impls.*;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;

import javax.annotation.Nullable;
import java.util.Random;

@Mixin(OHorse.class)
public abstract class OHorseMixin extends AbstractOMount implements DirtyCapabilityInterface, ITraitByBreedTypeHolder, IHungerHolder, ISleepAsLeaderHolder, ISickModHolder, IPregnancyHolder, IAgeHolder, IMountCareHolder {
    @Shadow(remap = false) public abstract boolean isDraftBreed();
    @Shadow(remap = false) public abstract boolean isWarmbloodedBreed();
    @Shadow(remap = false) public abstract boolean isRacingBreed();
    @Shadow(remap = false) public abstract boolean isPonyBreed();
    @Shadow(remap = false) public abstract boolean isStockBreed();
    @Shadow(remap = false) public abstract int getEyeVariant();

    @Shadow @Nullable public abstract SpawnGroupData finalizeSpawn(ServerLevelAccessor serverLevelAccessor, DifficultyInstance instance, MobSpawnType spawnType, @org.jetbrains.annotations.Nullable SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag);
    @Shadow public abstract void registerGoals();

    @Unique private MountCare scrapsExtras$care;

    @Unique
    private MountCare scrapsExtras$care() {
        if (scrapsExtras$care == null) {
            scrapsExtras$care = new MountCare(this, (Object) this instanceof Unicorn ? MountCare.UNICORN : MountCare.HORSE);
        }
        return scrapsExtras$care;
    }

    @Unique public MountCare scrapsExtras$getCare() {return scrapsExtras$care();}

    @Unique public boolean isHungry() {return scrapsExtras$care().hungry;}
    @Unique public void setHungry(boolean hungry) {scrapsExtras$care().hungry = hungry;}
    @Unique public int livestockOverhaulScraps$hungryTick() {return scrapsExtras$care().hungryTick;}
    @Unique public void setHungerTick(int hungryTick) {scrapsExtras$care().hungryTick = hungryTick;}
    @Unique public void setSickChanceMod(int sickChanceMod) {scrapsExtras$care().becomeSickChanceMod = sickChanceMod;}
    @Unique public void setSickChance(int sickChance) {scrapsExtras$care().becomeSickChance = sickChance;}


    @Unique public boolean sleepingAsLeader = false;
    @Unique public boolean isSleepingAsLeader() {return this.sleepingAsLeader;}
    @Unique public void setSleepingAsLeader(boolean sleepingAsLeader) {this.sleepingAsLeader = sleepingAsLeader;}

    @Unique public boolean pregnant = false;
    @Unique public boolean isPregnant() {return this.pregnant;}
    @Unique public void setPregnant(boolean pregnant) {this.pregnant = pregnant;}
    @Unique public int livestockOverhaulScraps$pregnantTick = 0;
    @Unique public int livestockOverhaulScraps$pregnantTick() {return livestockOverhaulScraps$pregnantTick;}

    @Unique public void setPregnantTick(int pregnantTick) {}

    @Unique public int livestockOverhaulScraps$ageInYearsTick;
    @Unique public void setAgeInYearsTick(int ageInYearsTick) {}
    @Unique public int livestockOverhaulScraps$ageInYears;
    @Unique public void setAgeInYears(int ageInYears) {}

    public OHorseMixin(EntityType<? extends OHorseMixin> entityType, Level level) {
        super(entityType, level);
        this.setHungry(false);
        this.setPregnant(false);
        this.setSleepingAsLeader(false);
    }

    /**
     * @author who do you think
     * @reason cuz i can
     */
    @Overwrite
    public ResourceLocation getDefaultLootTable() {
        return MountCare.lootTable(OHorse.TFC_LOOT_TABLE, OHorse.VANILLA_LOOT_TABLE, OHorse.LOOT_TABLE);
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
        tag.putInt("GestationTick", this.livestockOverhaulScraps$pregnantTick);
        tag.putInt("AgeInYears", this.livestockOverhaulScraps$ageInYears);
        tag.putBoolean("SleepingAsLeader", this.isSleepingAsLeader());
        tag.putBoolean("Pregnant", this.isPregnant());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void readData(CompoundTag tag, CallbackInfo ci) {
        scrapsExtras$care().load(tag);
        if (tag.contains("GestationTick")) {this.livestockOverhaulScraps$pregnantTick = tag.getInt("GestationTick");}
        if (tag.contains("AgeInYears")) {this.livestockOverhaulScraps$ageInYears = tag.getInt("AgeInYears");}
        if (tag.contains("SleepingAsLeader")) this.setSleepingAsLeader(tag.getBoolean("SleepingAsLeader"));
        if (tag.contains("Pregnant")) this.setPregnant(tag.getBoolean("Pregnant"));
    }

    @Inject(method = "finalizeSpawn", at = @At("TAIL"))
    private void spawn(ServerLevelAccessor serverLevelAccessor, DifficultyInstance instance, MobSpawnType spawnType, SpawnGroupData data, CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> cir) {
        Object self = this;
        if (self.getClass() == OHorse.class || self.getClass() == Unicorn.class) {
            scrapsExtras$care().onSpawn();
        }
    }


    @Unique
    public void setTraitByBreedType() {
        int trait = random.nextInt(Trait.values().length);

        if (this.isDraftBreed()) { //more likely to have strong and docile traits
            if (random.nextDouble() <= 0.15) {
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(trait);
                    SyncTraitPacket.syncToTracking(this, trait);
                });
            } else if (random.nextDouble() > 0.15) {
                int[] traits = {0, 5, 6, 10};
                int randomIndex = new Random().nextInt(traits.length);
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(traits[randomIndex]);
                    SyncTraitPacket.syncToTracking(this, traits[randomIndex]);
                });
            }
        } else if (this.isWarmbloodedBreed()) { //more likely to have athletic traits
            if (random.nextDouble() <= 0.15) {
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(trait);
                    SyncTraitPacket.syncToTracking(this, trait);
                });
            } else if (random.nextDouble() > 0.15) {
                int[] traits = {3, 4, 6, 8};
                int randomIndex = new Random().nextInt(traits.length);
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(traits[randomIndex]);
                    SyncTraitPacket.syncToTracking(this, traits[randomIndex]);
                });
            }
        } else if (this.isRacingBreed()) { //more likely to have high-energy traits
            if (random.nextDouble() <= 0.15) {
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(trait);
                    SyncTraitPacket.syncToTracking(this, trait);
                });
            } else if (random.nextDouble() > 0.15) {
                int[] traits = {2, 5, 4, 12};
                int randomIndex = new Random().nextInt(traits.length);
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(traits[randomIndex]);
                    SyncTraitPacket.syncToTracking(this, traits[randomIndex]);
                });
            }
        } else if (this.isPonyBreed()) { //more likely to have docile traits
            if (random.nextDouble() <= 0.15) {
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(trait);
                    SyncTraitPacket.syncToTracking(this, trait);
                });
            } else if (random.nextDouble() > 0.15) {
                int[] traits = {1, 4, 6, 9};
                int randomIndex = new Random().nextInt(traits.length);
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(traits[randomIndex]);
                    SyncTraitPacket.syncToTracking(this, traits[randomIndex]);
                });
            }
        } else if (this.isStockBreed()) { //more likely to have all-rounder traits
            if (random.nextDouble() <= 0.15) {
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(trait);
                    SyncTraitPacket.syncToTracking(this, trait);
                });
            } else if (random.nextDouble() > 0.15) {
                int[] traits = {1, 2, 3, 7};
                int randomIndex = new Random().nextInt(traits.length);
                this.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
                    cap.setTrait(traits[randomIndex]);
                    SyncTraitPacket.syncToTracking(this, traits[randomIndex]);
                });
            }
        }
    }

    @Inject(method = "registerControllers", at = @At("TAIL"), remap = false, cancellable = true)
    public void registerControllersTail(AnimatableManager.ControllerRegistrar controllers, CallbackInfo ci) {
        OHorse self = (OHorse) (Object) this;
        controllers.add(new AnimationController<>(self, "swimController", 2, state -> MountCare.swimAnimation(this, state)));
        controllers.add(new AnimationController<>(self, "sleepController", 2, state -> MountCare.sleepAnimation(this, state)));
        controllers.add(new AnimationController<>(self, "grazeController", 2, state -> MountCare.grazeAnimation(this, state)));
    }

    @Inject(method = "canMate", at = @At("HEAD"), cancellable = true)
    public void canMate(Animal animal, CallbackInfoReturnable<Boolean> cir) {
        if (this.isHungry() || livestockOverhaulScraps$pregnantTick > 0) cir.setReturnValue(false);
    }

    /**
     * @author DragN0007
     * @reason why are you asking me this on my own fucking code. i hate robots
     */
    @Overwrite
    public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        AbstractOMount foal;
        ImmunityCapabilityInterface immunityCap = this.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface traitCap = this.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

        if (ageableMob instanceof ODonkey partnerDonkey) {
            foal = EntityTypes.O_MULE_ENTITY.get().create(serverLevel);
            ImmunityCapabilityInterface partnerimmunityCap = partnerDonkey.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface foalimmunityCap = foal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partnerDonkey.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface foaltraitCap = foal.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            int overlayChance = this.random.nextInt(100);
            int overlay;
            if (overlayChance < ((100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get()) / 2)) {
                overlay = this.getOverlayVariant();
            } else if (overlayChance < (100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get())) {
                overlay = partnerDonkey.getOverlayVariant();
            } else {
                overlay = this.random.nextInt(EquineMarkingOverlay.values().length);
            }
            foal.setOverlayVariant(overlay);

            int variantChance = this.random.nextInt(100);
            int variant;
            if (variantChance < ((100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get()) / 2)) {
                variant = this.getVariant();
            } else {
                variant = this.random.nextInt(OHorseModel.Variant.values().length);
            }
            foal.setVariant(variant);

            if (this.isStockBreed() || this.isWarmbloodedBreed() || this.isRacingBreed()) {foal.setBreed(0);}
            if (this.isPonyBreed()) {foal.setBreed(1);}
            if (this.isDraftBreed()) {foal.setBreed(2);}

            int traitChance = this.random.nextInt(100);
            int trait;
            if (traitChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                trait = traitCap.getTrait();
                foaltraitCap.setTrait(trait);
                SyncTraitPacket.syncToTracking(foal, trait);
            } else if (traitChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                trait = partnertraitCap.getTrait();
                foaltraitCap.setTrait(trait);
                SyncTraitPacket.syncToTracking(foal, trait);
            } else {
                ((ITraitByBreedTypeHolder) foal).setTraitByBreedType();
            }

            int immunityChance = this.random.nextInt(100);
            int immunity;
            if (immunityChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                immunity = immunityCap.getImmunity();
                if (random.nextDouble() < 0.25) {
                    foalimmunityCap.setImmunity(immunity + random.nextInt(1,25));
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                } else {
                    foalimmunityCap.setImmunity(immunity);
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                }
            } else if (immunityChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                immunity = partnerimmunityCap.getImmunity();
                if (random.nextDouble() < 0.25) {
                    foalimmunityCap.setImmunity(immunity + random.nextInt(1,25));
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                } else {
                    foalimmunityCap.setImmunity(immunity);
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                }
            } else {
                int baseImmunity = random.nextInt(1, 100);
                foalimmunityCap.setImmunity(random.nextInt(baseImmunity));
                SyncImmunityPacket.syncToTracking(foal, random.nextInt(baseImmunity));
            }

            BabyTraitHelper.setTraitEffect(foal);
            ((ISickModHolder) foal).setSickChance(100 - foalimmunityCap.getImmunity());
            if (immunityCap.getImmunity() > 100) {
                immunityCap.setImmunity(100);
                SyncImmunityPacket.syncToTracking(this, 100);
            } else if (immunityCap.getImmunity() < 1) {
                immunityCap.setImmunity(1);
                SyncImmunityPacket.syncToTracking(this, 1);
            }

            foal.setGender(random.nextInt(Gender.values().length));

        } else {
            OHorse partner = (OHorse) ageableMob;
            foal = EntityTypes.O_HORSE_ENTITY.get().create(serverLevel);
            ImmunityCapabilityInterface partnerimmunityCap = partner.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface foalimmunityCap = foal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partner.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface foaltraitCap = foal.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            int breedChance = this.random.nextInt(100);
            int breed;
            if (breedChance < ((100 - LivestockOverhaulCommonConfig.BREED_CHANCE.get()) / 2)) {
                breed = this.getBreed();
            } else if (breedChance < (100 - LivestockOverhaulCommonConfig.BREED_CHANCE.get())) {
                breed = partner.getBreed();
            } else {
                if (!ModList.get().isLoaded("deadlydinos")) {
                    int[] breeds = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15, 16, 17, 18, 19, 20, 21};
                    int randomIndex = new Random().nextInt(breeds.length);
                    breed = (breeds[randomIndex]);
                } else {
                    breed = this.random.nextInt(HorseBreeds.values().length);
                }
            }
            foal.setBreed(breed);

            if (!(breedChance <= LivestockOverhaulCommonConfig.BREED_CHANCE.get())) {
                int variantChance = this.random.nextInt(100);
                int variant;
                if (variantChance < ((100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get()) / 2)) {
                    variant = this.getVariant();
                } else if (variantChance < (100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get())) {
                    variant = partner.getVariant();
                } else {
                    variant = this.random.nextInt(OHorseModel.Variant.values().length);
                }
                foal.setVariant(variant);
            } else if (breedChance <= LivestockOverhaulCommonConfig.BREED_CHANCE.get() && random.nextDouble() < 0.5) {
                ((OHorse) foal).setColorByBreed();
            }

            if (!(breedChance <= LivestockOverhaulCommonConfig.BREED_CHANCE.get())) {
                int overlayChance = this.random.nextInt(100);
                int overlay;
                if (overlayChance < ((100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get()) / 2)) {
                    overlay = this.getOverlayVariant();
                } else if (overlayChance < (100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get())) {
                    overlay = partner.getOverlayVariant();
                } else {
                    overlay = this.random.nextInt(EquineMarkingOverlay.values().length);
                }
                foal.setOverlayVariant(overlay);
            } else if (breedChance <= LivestockOverhaulCommonConfig.BREED_CHANCE.get() && random.nextDouble() < 0.5) {
                ((OHorse) foal).setMarkingByBreed();
            }

            int eyeColorChance = this.random.nextInt(100);
            int eyes;
            if (eyeColorChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                eyes = this.getEyeVariant();
            } else if (eyeColorChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                eyes = partner.getEyeVariant();
            } else {
                eyes = this.random.nextInt(EquineEyeColorOverlay.values().length);
            }
            ((OHorse) foal).setEyeVariant(eyes);

            int traitChance = this.random.nextInt(100);
            int trait;
            if (traitChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                trait = traitCap.getTrait();
                foaltraitCap.setTrait(trait);
                SyncTraitPacket.syncToTracking(foal, trait);
            } else if (traitChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                trait = partnertraitCap.getTrait();
                foaltraitCap.setTrait(trait);
                SyncTraitPacket.syncToTracking(foal, trait);
            } else {
                ((ITraitByBreedTypeHolder) foal).setTraitByBreedType();
            }

            int immunityChance = this.random.nextInt(100);
            int immunity;
            if (immunityChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                immunity = immunityCap.getImmunity();
                if (random.nextDouble() < 0.25) {
                    foalimmunityCap.setImmunity(immunity + random.nextInt(1,25));
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                } else {
                    foalimmunityCap.setImmunity(immunity);
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                }
            } else if (immunityChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                immunity = partnerimmunityCap.getImmunity();
                if (random.nextDouble() < 0.25) {
                    foalimmunityCap.setImmunity(immunity + random.nextInt(1,25));
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                } else {
                    foalimmunityCap.setImmunity(immunity);
                    SyncImmunityPacket.syncToTracking(foal, immunity);
                }
            } else {
                int baseImmunity = random.nextInt(1, 100);
                foalimmunityCap.setImmunity(random.nextInt(baseImmunity));
                SyncImmunityPacket.syncToTracking(foal, random.nextInt(baseImmunity));
            }

            BabyTraitHelper.setTraitEffect(foal);
            ((ISickModHolder) foal).setSickChance(100 - foalimmunityCap.getImmunity());
            if (immunityCap.getImmunity() > 100) {
                immunityCap.setImmunity(100);
                SyncImmunityPacket.syncToTracking(this, 100);
            } else if (immunityCap.getImmunity() < 1) {
                immunityCap.setImmunity(1);
                SyncImmunityPacket.syncToTracking(this, 1);
            }

            foal.setGender(random.nextInt(Gender.values().length));
            ((OHorse) foal).setFeatheringByBreed();
            ((OHorse) foal).setManeType(3);
            ((OHorse) foal).setTailType(2);

            if (this.random.nextInt(3) >= 1) {
                ((OHorse) foal).generateRandomOHorseJumpStrength();

                int betterSpeed = (int) Math.max(partner.getSpeed(), this.random.nextInt(10) + 20);
                foal.setSpeed(betterSpeed);

                int betterHealth = (int) Math.max(partner.getHealth(), this.random.nextInt(20) + 40);
                foal.setHealth(betterHealth);

                //generate random stats of the breed standard of the baby if the breed is random
            } else if (breedChance == 0) {
                ((OHorse) foal).randomizeOHorseAttributes();
            }
        }

        CompoundTag nbt = this.getPersistentData();
        nbt.putUUID("current_partner", ageableMob.getUUID());

        this.setOffspringAttributes(ageableMob, foal);
        return foal;
    }

//    @Inject(method = "aiStep", at = @At("HEAD"))
//    protected void aiStep(CallbackInfo ci) {
//        if (!this.level().isClientSide) {
//            if (ScrapsExtrasCommonConfig.GESTATION.get()) {
//                if (this.livestockOverhaulScraps$pregnantTick > 0) {
//                    livestockOverhaulScraps$pregnantTick--;
//                    this.setPregnantTick(livestockOverhaulScraps$pregnantTick);
//                    if (this.livestockOverhaulScraps$pregnantTick <= 0) {
//                        this.spawnGestationChildFromBreeding();
//                    }
//                }
//            }
//        }
//    }
//
//    @Override
//    public void spawnChildFromBreeding(ServerLevel p_27564_, Animal p_27565_) {
//        if (LivestockOverhaulCommonConfig.GENDERS_AFFECT_BREEDING.get()) {
//            if (this.isFemale()) {
//                this.livestockOverhaulScraps$pregnantTick = ScrapsExtrasCommonConfig.LARGE_GESTATION_TIME.get();
//                this.setPregnantTick(ScrapsExtrasCommonConfig.LARGE_GESTATION_TIME.get());
//                this.setPregnant(true);
//            }
//        }
//    }
//
//    @Unique
//    private void spawnGestationChildFromBreeding() {
//        CompoundTag nbt = this.getPersistentData();
//        if (this.level() instanceof ServerLevel serverLevel && nbt.hasUUID("current_partner")) {
//            UUID partnerUUID = nbt.getUUID("current_partner");
//            Entity entity = serverLevel.getEntity(partnerUUID);
//
//            if (entity instanceof Animal parent) {
//                AgeableMob baby = parent.getBreedOffspring((ServerLevel) this.level(), parent);
//                CompoundTag babyNBT = baby.getPersistentData();
//                baby.setBaby(true);
//                baby.moveTo(this.getX(), this.getY(), this.getZ());
//                this.level().addFreshEntity(baby);
//                babyNBT.putBoolean("spawned_from_pregnancy", true);
//            }
//        } else {
//            //revert back to just making a baby from the mom's DNA if the dad can't be found (lesbian win)
//            AgeableMob baby = this.getBreedOffspring((ServerLevel) this.level(), this);
//            CompoundTag babyNBT = baby.getPersistentData();
//            baby.setBaby(true);
//            baby.moveTo(this.getX(), this.getY(), this.getZ());
//            this.level().addFreshEntity(baby);
//            babyNBT.putBoolean("spawned_from_pregnancy", true);
//        }
//
//        this.level().playSound(null, this, SoundEvents.BEEHIVE_EXIT, SoundSource.NEUTRAL, 1.0F, Mth.randomBetween(this.level().random, 0.8F, 1.2F));
//        this.livestockOverhaulScraps$pregnantTick = 0;
//        this.setPregnantTick(0);
//        this.setPregnant(false);
//    }

    /**
     * @author
     * @reason
     */
    @Overwrite
    public void dropCustomDeathLoot(DamageSource p_33574_, int p_33575_, boolean p_33576_) {
        super.dropCustomDeathLoot(p_33574_, p_33575_, p_33576_);
        Random random = new Random();

        if (!LivestockOverhaulCommonConfig.USE_VANILLA_LOOT.get() && !ModList.get().isLoaded("tfc") && !ScrapsExtrasCommonConfig.BUTCHERING.get()) {
            if (this.isDraftBreed()) {
                if (random.nextDouble() < 0.40) {
                    this.spawnAtLocation(new ItemStack(LOItems.HORSE.get(), 2), 0F);
                    this.spawnAtLocation(new ItemStack(Items.LEATHER, 2), 0F);
                } else if (random.nextDouble() > 0.40) {
                    this.spawnAtLocation(new ItemStack(LOItems.HORSE.get(), 1), 0F);
                    this.spawnAtLocation(new ItemStack(Items.LEATHER, 1), 0F);
                }
            }

            if (this.isWarmbloodedBreed()) {
                if (random.nextDouble() < 0.20) {
                    this.spawnAtLocation(new ItemStack(LOItems.HORSE.get(), 1), 0F);
                    this.spawnAtLocation(new ItemStack(Items.LEATHER, 1), 0F);
                }
            }

            if (this.isStockBreed()) {
                if (random.nextDouble() < 0.10) {
                    this.spawnAtLocation(new ItemStack(LOItems.HORSE.get(), 1), 0F);
                    this.spawnAtLocation(new ItemStack(Items.LEATHER, 1), 0F);
                }
            }

            if (ModList.get().isLoaded("create")) {
                ResourceLocation resourceLocation = new ResourceLocation("create", "superglue");
                Item createSuperglue = ForgeRegistries.ITEMS.getValue(resourceLocation);
                if (random.nextDouble() < 0.25) {
                    this.spawnAtLocation(createSuperglue.getDefaultInstance());
                }
            }
        }
    }
}

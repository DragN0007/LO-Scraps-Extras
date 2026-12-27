package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.EntityTypes;
import com.dragn0007.dragnlivestock.entities.donkey.ODonkey;
import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnlivestock.entities.horse.OHorseModel;
import com.dragn0007.dragnlivestock.entities.mule.OMule;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnlivestock.entities.util.marking_layer.EquineEyeColorOverlay;
import com.dragn0007.dragnlivestock.entities.util.marking_layer.EquineMarkingOverlay;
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
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.IMountCareHolder;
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
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.fml.ModList;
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

@Mixin(ODonkey.class)
public abstract class ODonkeyMixin extends AbstractOMount implements DirtyCapabilityInterface, IHungerHolder, ISickModHolder, IMountCareHolder {

    @Shadow(remap = false) public abstract int getEyeVariant();

    @Shadow @Nullable public abstract SpawnGroupData finalizeSpawn(ServerLevelAccessor serverLevelAccessor, DifficultyInstance instance, MobSpawnType spawnType, @org.jetbrains.annotations.Nullable SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag);
    @Shadow public abstract void registerGoals();

    @Unique private MountCare scrapsExtras$care;

    /**
     * @author who do you think
     * @reason cuz i can
     */
    @Overwrite
    public ResourceLocation getDefaultLootTable() {
        return MountCare.lootTable(ODonkey.TFC_LOOT_TABLE, ODonkey.VANILLA_LOOT_TABLE, ODonkey.LOOT_TABLE);
    }

    @Unique
    private MountCare scrapsExtras$care() {
        if (scrapsExtras$care == null) scrapsExtras$care = new MountCare(this, MountCare.DONKEY);
        return scrapsExtras$care;
    }

    @Unique public MountCare scrapsExtras$getCare() {return scrapsExtras$care();}
    @Unique public boolean isHungry() {return scrapsExtras$care().hungry;}
    @Unique public void setHungry(boolean hungry) {scrapsExtras$care().hungry = hungry;}
    @Unique public int livestockOverhaulScraps$hungryTick() {return scrapsExtras$care().hungryTick;}
    @Unique public void setHungerTick(int hungryTick) {scrapsExtras$care().hungryTick = hungryTick;}
    @Unique public void setSickChanceMod(int sickChanceMod) {scrapsExtras$care().becomeSickChanceMod = sickChanceMod;}
    @Unique public void setSickChance(int sickChance) {scrapsExtras$care().becomeSickChance = sickChance;}

    public ODonkeyMixin(EntityType<? extends ODonkeyMixin> entityType, Level level) {
        super(entityType, level);
        this.setHungry(false);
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
        ODonkey self = (ODonkey) (Object) this;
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
        AbstractOMount foal;
        ImmunityCapabilityInterface immunityCap = this.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
        TraitCapabilityInterface traitCap = this.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

        if (ageableMob instanceof OHorse partnerHorse) {
            foal = EntityTypes.O_MULE_ENTITY.get().create(serverLevel);
            ImmunityCapabilityInterface partnerimmunityCap = partnerHorse.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface foalimmunityCap = foal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partnerHorse.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface foaltraitCap = foal.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            CompoundTag nbt = this.getPersistentData();
            nbt.putBoolean("loextras_initialized", true);

            int overlayChance = this.random.nextInt(100);
            int overlay;
            if (overlayChance < ((100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get()) / 2)) {
                overlay = this.getOverlayVariant();
            } else if (overlayChance < (100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get())) {
                overlay = partnerHorse.getOverlayVariant();
            } else {
                overlay = this.random.nextInt(EquineMarkingOverlay.values().length);
            }

            foal.setOverlayVariant(overlay);

            int variantChance = this.random.nextInt(100);
            int variant;
            if (variantChance < ((100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get()) / 2)) {
                variant = partnerHorse.getVariant();
            } else {
                variant = this.random.nextInt(OHorseModel.Variant.values().length);
            }
            foal.setVariant(variant);

            if (partnerHorse.isStockBreed() || partnerHorse.isWarmbloodedBreed() || partnerHorse.isRacingBreed()) foal.setBreed(0);
            if (partnerHorse.isPonyBreed()) foal.setBreed(1);
            if (partnerHorse.isDraftBreed()) foal.setBreed(2);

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
                trait = random.nextInt(Trait.values().length);
                foaltraitCap.setTrait(trait);
                SyncTraitPacket.syncToTracking(foal, trait);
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
            ODonkey partner = (ODonkey) ageableMob;
            foal = EntityTypes.O_DONKEY_ENTITY.get().create(serverLevel);
            ImmunityCapabilityInterface partnerimmunityCap = partner.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface foalimmunityCap = foal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partner.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface foaltraitCap = foal.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            CompoundTag nbt = this.getPersistentData();
            if (!nbt.getBoolean("loextras_initialized") || !nbt.contains("loextras_initialized")) {
                nbt.putBoolean("loextras_initialized", true);
            }
            this.getPersistentData().putString("forge:spawn_type", "BREEDING");
            System.out.println(foal.getSpawnType());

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

            int eyeColorChance = this.random.nextInt(100);
            int eyes;
            if (eyeColorChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                eyes = this.getEyeVariant();
            } else if (eyeColorChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                eyes = partner.getEyeVariant();
            } else {
                eyes = this.random.nextInt(EquineEyeColorOverlay.values().length);
            }
            ((ODonkey) foal).setEyeVariant(eyes);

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
                trait = random.nextInt(Trait.values().length);
                foaltraitCap.setTrait(trait);
                SyncTraitPacket.syncToTracking(foal, trait);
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

            if (this.random.nextInt(3) >= 1) {
                ((ODonkey) foal).generateRandomJumpStrength();

                int betterSpeed = (int) Math.max(partner.getSpeed(), this.random.nextInt(10) + 20);
                foal.setSpeed(betterSpeed);

                int betterHealth = (int) Math.max(partner.getHealth(), this.random.nextInt(20) + 40);
                foal.setHealth(betterHealth);
            }
        }

        this.setOffspringAttributes(ageableMob, foal);
        return foal;
    }

}

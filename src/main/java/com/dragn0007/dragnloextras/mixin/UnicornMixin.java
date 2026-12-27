package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.EntityTypes;
import com.dragn0007.dragnlivestock.entities.ai.HorseFollowHerdLeaderGoal;
import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnlivestock.entities.horse.OHorseModel;
import com.dragn0007.dragnlivestock.entities.unicorn.Unicorn;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnlivestock.entities.util.marking_layer.EquineEyeColorOverlay;
import com.dragn0007.dragnlivestock.entities.util.marking_layer.EquineMarkingOverlay;
import com.dragn0007.dragnlivestock.util.LivestockOverhaulCommonConfig;
import com.dragn0007.dragnloextras.capabilities.DirtyCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.ImmunityCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.EquineSleepGoal;
import com.dragn0007.dragnloextras.entity.ai.FleeRainGoal;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.items.custom.HalterItem;
import com.dragn0007.dragnloextras.network.SyncHalterColorPacket;
import com.dragn0007.dragnloextras.network.SyncHalterLayerPacket;
import com.dragn0007.dragnloextras.network.SyncImmunityPacket;
import com.dragn0007.dragnloextras.network.SyncTraitPacket;
import com.dragn0007.dragnloextras.util.BabyTraitHelper;
import com.dragn0007.dragnloextras.util.BaseTraitHelper;
import com.dragn0007.dragnloextras.util.MountCare;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.IHungerHolder;
import com.dragn0007.dragnloextras.util.impls.ISickModHolder;
import com.dragn0007.dragnloextras.util.impls.ITraitByBreedTypeHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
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

import javax.annotation.Nullable;

@Mixin(Unicorn.class)
public abstract class UnicornMixin extends AbstractOMount {

    @Shadow(remap = false) public abstract int getEyeVariant();
    @Shadow(remap = false) public abstract int getSpecies();
    @Shadow(remap = false) public abstract int getHornVariant();

    public UnicornMixin(EntityType<? extends UnicornMixin> entityType, Level level) {
        super(entityType, level);
    }

    /**
     * @author who do you think
     * @reason cuz i can
     */
    @Overwrite
    public ResourceLocation getDefaultLootTable() {
        return MountCare.lootTable(Unicorn.TFC_LOOT_TABLE, Unicorn.VANILLA_LOOT_TABLE, Unicorn.LOOT_TABLE);
    }

    // hungry unicorns won't breed (Unicorn.canMate doesn't call the horse's canMate)
    @Inject(method = "canMate", at = @At("HEAD"), cancellable = true)
    public void canMate(Animal animal, CallbackInfoReturnable<Boolean> cir) {
        if (((IHungerHolder) (Object) this).isHungry()) cir.setReturnValue(false);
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

        if (ageableMob instanceof OHorse partnerHorse && ageableMob.getClass() == OHorse.class) {
            if (random.nextDouble() > 0.05) {
                foal = EntityTypes.O_HORSE_ENTITY.get().create(serverLevel);
            } else {
                foal = EntityTypes.UNICORN_ENTITY.get().create(serverLevel);
            }

            ImmunityCapabilityInterface partnerimmunityCap = partnerHorse.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface foalimmunityCap = foal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partnerHorse.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface foaltraitCap = foal.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            int overlayChance = this.random.nextInt(100);
            int overlay;
            if (overlayChance < ((100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get()) / 2)) {
                overlay = this.getOverlayVariant();
            } else if (overlayChance < (100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get())) {
                overlay = partnerHorse.getOverlayVariant();
            } else {
                overlay = this.random.nextInt(EquineMarkingOverlay.values().length);
            }
            (foal).setVariant(overlay);

            ((OHorse) foal).setManeType(3);
            ((OHorse) foal).setTailType(3);
            (foal).setOverlayVariant(overlay);
            (foal).setVariant(random.nextInt(OHorseModel.Variant.values().length));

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

            CompoundTag nbt = this.getPersistentData();
            if (!nbt.getBoolean("loextras_initialized") || !nbt.contains("loextras_initialized")) {
                nbt.putBoolean("loextras_initialized", true);
            }

        } else {
            Unicorn partner = (Unicorn) ageableMob;
            foal = EntityTypes.UNICORN_ENTITY.get().create(serverLevel);
            ImmunityCapabilityInterface partnerimmunityCap = partner.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            ImmunityCapabilityInterface foalimmunityCap = foal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
            TraitCapabilityInterface partnertraitCap = partner.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
            TraitCapabilityInterface foaltraitCap = foal.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);

            int breed;
            breed = (this.random.nextInt(2) == 0) ? this.getSpecies() : partner.getSpecies();
            ((Unicorn) foal).setSpecies(breed);

            int variantChance = this.random.nextInt(100);
            int variant;
            if (variantChance < ((100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get()) / 2)) {
                variant = this.getVariant();
            } else if (variantChance < (100 - LivestockOverhaulCommonConfig.COAT_CHANCE.get())) {
                variant = partner.getVariant();
            } else {
                variant = this.random.nextInt(OHorseModel.Variant.values().length);
            }
            (foal).setVariant(variant);

            int overlayChance = this.random.nextInt(100);
            int overlay;
            if (overlayChance < ((100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get()) / 2)) {
                overlay = this.getOverlayVariant();
            } else if (overlayChance < (100 - LivestockOverhaulCommonConfig.MARKING_CHANCE.get())) {
                overlay = partner.getOverlayVariant();
            } else {
                overlay = this.random.nextInt(EquineMarkingOverlay.values().length);
            }
            (foal).setOverlayVariant(overlay);

            int eyeColorChance = this.random.nextInt(100);
            int eyes;
            if (eyeColorChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                eyes = this.getEyeVariant();
            } else if (eyeColorChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                eyes = partner.getEyeVariant();
            } else {
                eyes = this.random.nextInt(EquineEyeColorOverlay.values().length);
            }
            ((Unicorn) foal).setEyeVariant(eyes);

            int hornColorChance = this.random.nextInt(100);
            int horn;
            if (hornColorChance < ((100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get()) / 2)) {
                horn = this.getHornVariant();
            } else if (hornColorChance < (100 - LivestockOverhaulCommonConfig.OTHER_CHANCE.get())) {
                horn = partner.getHornVariant();
            } else {
                horn = this.random.nextInt(EquineEyeColorOverlay.values().length);
            }
            ((Unicorn) foal).setHornVariant(horn);

            foal.setGender(random.nextInt(Unicorn.Gender.values().length));

            ((Unicorn) foal).setFeatheringByBreed();
            ((Unicorn) foal).setManeType(3);

            if (this.random.nextInt(3) >= 1) {
                ((Unicorn) foal).generateRandomOHorseJumpStrength();

                int betterSpeed = (int) Math.max(partner.getSpeed(), this.random.nextInt(10) + 20);
                foal.setSpeed(betterSpeed);

                int betterHealth = (int) Math.max(partner.getHealth(), this.random.nextInt(20) + 40);
                foal.setHealth(betterHealth);
            }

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
        }

        CompoundTag nbt = this.getPersistentData();
        if (!nbt.getBoolean("loextras_initialized") || !nbt.contains("loextras_initialized")) {
            nbt.putBoolean("loextras_initialized", true);
        }

        this.setOffspringAttributes(ageableMob, foal);
        return foal;
    }

}

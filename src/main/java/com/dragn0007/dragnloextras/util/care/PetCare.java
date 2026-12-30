package com.dragn0007.dragnloextras.util.care;

import com.dragn0007.dragnloextras.blocks.custom.FeedBowlBlock;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.network.SyncSpikeCollarLayerPacket;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnpets.entities.wolf.OWolf;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.Tags;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

public class PetCare extends AnimalCare {

    public record Profile(ForgeConfigSpec.ConfigValue<Integer> feedTick, ForgeConfigSpec.BooleanValue needsFood,
                          boolean hygiene, boolean spikeCollar, boolean traitsByBreed) {
    }

    public static final Profile DOG = new Profile(ScrapsExtrasCommonConfig.DOG_FEED_TICK, ScrapsExtrasCommonConfig.DOG_FOOD, true, true, true);
    public static final Profile WOLF = new Profile(ScrapsExtrasCommonConfig.WOLF_FEED_TICK, ScrapsExtrasCommonConfig.WOLF_FOOD, true, true, false);
    public static final Profile CAT = new Profile(ScrapsExtrasCommonConfig.CAT_FEED_TICK, ScrapsExtrasCommonConfig.CAT_FOOD, false, false, false);
    public static final Profile OCELOT = new Profile(ScrapsExtrasCommonConfig.OCELOT_FEED_TICK, ScrapsExtrasCommonConfig.OCELOT_FOOD, false, false, false);

    // a sitting pet checks for a nearby bowl this often (5 seconds)
    private static final int SITTING_MEAL_INTERVAL = 100;

    private final TamableAnimal pet;
    private final Profile profile;
    // whether it's wearing a collar (spikes go on the collar); always false for pets without spike collars
    private final BooleanSupplier collared;

    public PetCare(TamableAnimal pet, Profile profile, BooleanSupplier collared) {
        super(pet);
        this.pet = pet;
        this.profile = profile;
        this.collared = collared;
    }

    public PetCare(TamableAnimal pet, Profile profile) {
        this(pet, profile, () -> false);
    }

    // -- animal care --

    @Override
    public boolean isTamed() {
        return pet.isTame();
    }

    @Override
    protected int feedTick() {
        return profile.feedTick().get();
    }

    @Override
    protected boolean needsFood() {
        return profile.needsFood().get();
    }

    @Override
    protected boolean hasHygiene() {
        return profile.hygiene();
    }

    @Override
    protected SoundEvent eatSound() {
        return SoundEvents.GENERIC_EAT;
    }

    @Override
    protected boolean traitsByBreed() {
        return profile.traitsByBreed();
    }

    @Override
    protected void rollAilments() {
        if (ScrapsExtrasCommonConfig.EAR_INFECTION.get()) maybeGetSick(SEEffects.EAR_INFECTION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.MANGE.get()) maybeGetSick(SEEffects.MANGE.get(), 0.05);
        if (ScrapsExtrasCommonConfig.FLEA_INFESTATION.get()) maybeGetSick(SEEffects.FLEA_INFESTATION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.RINGWORM.get()) maybeGetSick(SEEffects.RINGWORM.get(), 0.03);
        tickHeartworms(0.05);
    }

    // ---------- food: bowls ----------

    @Override
    public int foodIn(BlockState state) {
        return state.getBlock() instanceof FeedBowlBlock bowl ? bowl.getFoodAmount(state) : 0;
    }

    @Override
    protected BlockState withFood(BlockState state, int amount) {
        return state.setValue(FeedBowlBlock.FOOD_AMOUNT, amount).setValue(FeedBowlBlock.FEED, amount > 0);
    }

    @Override
    public int feederSearchRadius() {
        return ScrapsExtrasCommonConfig.MAX_BOWL_RANGE.get();
    }

    // a sitting pet stays where it was told; it eats from a nearby bowl instead (see tick)
    @Override
    public boolean canGoForFood() {
        return super.canGoForFood() && !isSitting();
    }

    private boolean isSitting() {
        return pet.isOrderedToSit() || pet.isInSittingPose();
    }

    @Override
    public void tick(GoalSelector goals) {
        super.tick(goals);
        // a sitting pet eats from the nearest bowl within "Max Bowl Range", so it doesn't starve while it waits
        if (!pet.level().isClientSide && isSitting() && pet.tickCount % SITTING_MEAL_INTERVAL == 0
                && ScrapsExtrasCommonConfig.SEEK_FOOD.get() && wantsFood()) {
            BlockPos bowl = findNearest(feederSearchRadius(), pos -> foodIn(pet.level().getBlockState(pos)) > 0);
            if (bowl != null) eatFrom(pet.level(), bowl);
        }
    }

    // ---------- spike collars ----------

    @Override
    public void hurt(DamageSource source, float damage) {
        // a spike collar hurts whatever attacks it (wolves take more)
        if (profile.spikeCollar() && ScrapsExtrasCommonConfig.SPIKE_COLLAR.get() && source.getEntity() instanceof Mob attacker) {
            pet.getCapability(SECapabilities.SPIKE_COLLAR_CAPABILITY).ifPresent(cap -> {
                if (cap.hasSpikeCollar()) {
                    float spikeDamage = attacker instanceof OWolf ? 8 + pet.getRandom().nextInt(12) : 2 + pet.getRandom().nextInt(8);
                    attacker.hurt(pet.damageSources().thorns(pet), spikeDamage);
                    pet.playSound(SoundEvents.THORNS_HIT, 0.5F, 1.0F);
                }
            });
        }
        super.hurt(source, damage);
    }

    // ---------- right-click ----------

    @Nullable
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        InteractionResult shared = super.interact(player, hand);
        if (shared != null || pet.level().isClientSide) return shared;
        ItemStack stack = player.getItemInHand(hand);

        if (stack.is(SEItems.KIBBLE.get())) {
            feed(player, stack, ScrapsExtrasCommonConfig.KIBBLE_FILL.get());
            return done();
        } else if (stack.is(SEItems.HEARTY_KIBBLE.get())) {
            feedHearty(player, stack, ScrapsExtrasCommonConfig.HEARTY_KIBBLE_FILL.get());
            return done();
        }

        if (profile.spikeCollar()) {
            // spikes go on a collar
            if (stack.is(SEItems.COLLAR_SPIKES.get()) && collared.getAsBoolean()) {
                pet.getCapability(SECapabilities.SPIKE_COLLAR_CAPABILITY).ifPresent(cap -> {
                    cap.setSpikeCollared(true);
                    SyncSpikeCollarLayerPacket.syncToTracking(pet, true);
                });
                if (!player.getAbilities().instabuild) stack.shrink(1);
                pet.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 0.5f, 1f);
                return done();
            }
            // shears take the spikes back off
            if (stack.is(Tags.Items.SHEARS) && pet.getCapability(SECapabilities.SPIKE_COLLAR_CAPABILITY).map(cap -> cap.hasSpikeCollar()).orElse(false)) {
                pet.getCapability(SECapabilities.SPIKE_COLLAR_CAPABILITY).ifPresent(cap -> {
                    cap.setSpikeCollared(false);
                    SyncSpikeCollarLayerPacket.syncToTracking(pet, false);
                });
                pet.spawnAtLocation(SEItems.COLLAR_SPIKES.get());
                pet.playSound(SoundEvents.SHEEP_SHEAR, 0.5f, 1f);
                return done();
            }
        }

        return null;
    }
}
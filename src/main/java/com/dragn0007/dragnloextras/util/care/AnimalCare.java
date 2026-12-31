package com.dragn0007.dragnloextras.util.care;

import com.dragn0007.dragnloextras.capabilities.ImmunityCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.SleepingCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.FleeRainGoal;
import com.dragn0007.dragnloextras.entity.ai.SeekFoodGoal;
import com.dragn0007.dragnloextras.entity.ai.SleepGoal;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.network.SyncDirtyLayerPacket;
import com.dragn0007.dragnloextras.network.SyncImmunityPacket;
import com.dragn0007.dragnloextras.util.BaseImmunityHelper;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.traits.BaseTraitHelper;
import com.dragn0007.dragnloextras.util.traits.Trait;
import com.dragn0007.dragnloextras.util.traits.TraitConversion;
import com.dragn0007.dragnloextras.util.traits.TraitStats;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;


public abstract class AnimalCare {

    // sick check timer (3x a minecraft day)
    protected static final int SICK_PERIOD = 72000;

    // hunger meter (100 = full, 0 = hungry)
    public static final int FULL = 100;

    protected final Animal animal;

    public boolean hungry = false;
    public int hungryTick = 0;
    public int dirtyTick;
    public int beMeanTick;
    public final int beMeanTargetTick;
    public int sickTick;
    public final int becomeSickRand;
    public int becomeSickChance = 0;
    public int becomeSickChanceMod = 0;
    public int sickModDissipateTick = SICK_PERIOD;
    public int heartwormMedTick;
    // true while SeekFoodGoal is taking it to food (not saved). Horses leave their herd while it's on.
    public boolean seekingFood = false;
    private int oldTrait = Trait.UNASSIGNED;
    private boolean traitChecked = false;

    protected AnimalCare(Animal animal) {
        this.animal = animal;
        RandomSource random = animal.getRandom();
        this.beMeanTargetTick = random.nextInt(24000) + 1200;
        this.becomeSickRand = random.nextInt(100);
    }

    // -- differences --

    public abstract boolean isTamed();

    // ticks for a full meter to drain to 0 (the "... Feed Tick" config)
    protected abstract int feedTick();

    // the "... Need Food" config for this animal
    protected abstract boolean needsFood();

    // cats and ocelots keep themselves clean
    protected abstract boolean hasHygiene();

    protected abstract SoundEvent eatSound();

    // the starting trait leans toward the breed (see ITraitByBreedTypeHolder)
    protected abstract boolean traitsByBreed();

    // -1 rolls a random starting immunity; anything else is fixed (unicorns: 100)
    protected int startingImmunity() {
        return -1;
    }

    // ailments that can start on their own (see maybeGetSick). Called every tick while tamed.
    protected abstract void rollAilments();

    // ailments it can catch from nearby animals
    protected MobEffect[] contagious() {
        return new MobEffect[] {SEEffects.MANGE.get(), SEEffects.FLEA_INFESTATION.get(), SEEffects.RINGWORM.get(), SEEffects.RABIES.get()};
    }

    // conditions that build up over time (saddle sores, rain rot...). Called every tick while tamed.
    protected void tickConditions() {}

    // food in this block that this animal eats from (troughs for mounts, bowls for pets), or 0
    public abstract int foodIn(BlockState state);

    // the same feeder holding a different amount of food
    protected abstract BlockState withFood(BlockState state, int amount);

    // how far it looks for a feeder
    public abstract int feederSearchRadius();

    // -- goals --

    public void addGoals(GoalSelector goals) {
        goals.addGoal(0, createSleepGoal());
        goals.addGoal(1, new FleeRainGoal(animal, 1.2F));
        goals.addGoal(2, new SeekFoodGoal(animal, this, 1.0));
        // rabid animals attack
        goals.addGoal(1, new NearestAttackableTargetGoal<>(animal, LivingEntity.class, 10, true, false, entity ->
                isAttackTarget(entity) && !animal.isBaby() && animal.hasEffect(SEEffects.RABIES.get())));
        // mean animals attack once their mean timer is up
        goals.addGoal(1, new NearestAttackableTargetGoal<>(animal, LivingEntity.class, 10, true, false, entity ->
                isAttackTarget(entity) && !animal.isBaby() && TraitStats.trait(animal) == 12 && beMeanTick >= beMeanTargetTick));
    }

    protected Goal createSleepGoal() {
        return new SleepGoal(animal);
    }

    private static boolean isAttackTarget(LivingEntity entity) {
        return entity instanceof Player || entity instanceof Villager || entity instanceof Animal;
    }

    // -- tick --

    public void tick(GoalSelector goals) {
        if (!animal.level().isClientSide) {
            if (ScrapsExtrasCommonConfig.SLEEPING.get()) {
                SleepingCapabilityInterface sleepingCap = animal.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
                if (sleepingCap != null && (sleepingCap.isSleeping() || isRestingAsLeader())) {
                    goals.getAvailableGoals().removeIf(goal -> goal.getGoal() instanceof LookAtPlayerGoal);
                }
            }

            if (isTamed()) {
                if (ScrapsExtrasCommonConfig.AILMENT_SYSTEM.get()) tickAilments();
                if (ScrapsExtrasCommonConfig.FEEDING_SYSTEM.get() && needsFood()) tickHunger();
                if (ScrapsExtrasCommonConfig.HYGIENE_SYSTEM.get() && hasHygiene()) tickHygiene();
            }
        }

        if (!animal.level().isClientSide && !traitChecked) {
            traitChecked = true;
            TraitConversion.check(animal, oldTrait, traitsByBreed());
        }
        int trait = TraitStats.trait(animal);
        TraitStats.tickBehaviour(animal, trait);
        if (ScrapsExtrasCommonConfig.TRAITS_SYSTEM.get() && trait == 12) {
            beMeanTick++;
            if (beMeanTick >= beMeanTargetTick) {
                beMeanTick = 0;
            }
        }
    }


    // a herd leader stays awake while the herd sleeps (horses)
    protected boolean isRestingAsLeader() {
        return false;
    }

    // -- ailments --

    private void tickAilments() {
        RandomSource random = animal.getRandom();

        // temporary changes to the sick chance wear off after a while
        if (becomeSickChanceMod != 0) {
            sickModDissipateTick--;
            if (sickModDissipateTick <= 0) {
                becomeSickChance = becomeSickChance - becomeSickChanceMod;
                becomeSickChanceMod = 0;
                sickModDissipateTick = SICK_PERIOD;
            }
        }
        becomeSickChance = Math.max(0, Math.min(100, becomeSickChance));

        sickTick++;

        // catching things from nearby animals: checked once a second; the chance is 20x so the odds stay the same
        if (animal.tickCount % 20 == 0) {
            AABB searchBox = animal.getBoundingBox().inflate(5.0);
            List<LivingEntity> nearby = animal.level().getEntitiesOfClass(LivingEntity.class, searchBox);
            for (LivingEntity target : nearby) {
                if (target == animal) continue;
                if (random.nextDouble() <= 0.02) {
                    for (MobEffect effect : contagious()) catchFrom(target, effect);
                }
            }
        }

        rollAilments();
        if (sickTick >= SICK_PERIOD) {
            sickTick = 0;
        }
        tickConditions();
    }

    // true if this animal's sickness roll is low enough to catch things
    protected boolean canGetSick() {
        int chance = becomeSickChance + (animal.hasEffect(SEEffects.IMMUNOCOMPROMISED.get()) ? 25 : 0);
        return becomeSickRand <= chance;
    }

    // a sick check is due and this animal can get sick
    protected boolean sickCheckDue() {
        return sickTick >= SICK_PERIOD && canGetSick();
    }

    private void catchFrom(LivingEntity target, MobEffect effect) {
        if (target.hasEffect(effect) && canGetSick()) addForever(effect);
    }

    // on a sick check, a chance to come down with this ailment
    protected void maybeGetSick(MobEffect effect, double chance) {
        if (sickCheckDue() && animal.getRandom().nextDouble() <= chance) addForever(effect);
    }

    // heartworm medicine protects for a while
    protected void tickHeartworms(double chance) {
        if (!ScrapsExtrasCommonConfig.HEARTWORMS.get()) return;
        if (heartwormMedTick > 0) heartwormMedTick--;
        if (heartwormMedTick <= 0) maybeGetSick(SEEffects.HEARTWORMS.get(), chance);
    }

    protected void addForever(MobEffect effect) {
        animal.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, false, false));
    }

    // -- hunger --

    private int safeFeedTick() {
        return Math.max(1, feedTick());
    }

    public int fullness() {
        return Math.max(0, FULL - (int) ((long) hungryTick * FULL / safeFeedTick()));
    }

    protected void setFullness(int fullness) {
        hungryTick = (int) ((long) (FULL - fullness) * safeFeedTick() / FULL);
        if (fullness > 0 && hungry) {
            hungry = false;
            if (animal.hasEffect(SEEffects.HUNGER.get())) animal.removeEffect(SEEffects.HUNGER.get());
        }
    }

    private void tickHunger() {
        if (hungry) return;
        hungryTick++;
        if (hungryTick >= safeFeedTick()) {
            hungryTick = safeFeedTick();
            hungry = true;
            addForever(SEEffects.HUNGER.get());
        }
    }

    public boolean wantsFood() {
        return isTamed() && ScrapsExtrasCommonConfig.FEEDING_SYSTEM.get() && needsFood()
                && fullness() <= ScrapsExtrasCommonConfig.SEEK_FOOD_BELOW.get();
    }

    public int roomForFood() {
        return FULL - fullness();
    }

    public void eatFood(int amount) {
        setFullness(Math.min(FULL, fullness() + amount));
        animal.playSound(eatSound(), 0.5F, 1F);
    }

    public void eatFrom(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        int food = foodIn(state);
        if (food <= 0) return;
        int eaten = Math.min(food, roomForFood());
        level.setBlockAndUpdate(pos, withFood(state, food - eaten));
        eatFood(eaten);
    }

    // -- find food --

    // free to walk to food: not ridden or asleep (MountCare / PetCare add their own)
    public boolean canGoForFood() {
        if (animal.isVehicle()) return false;
        SleepingCapabilityInterface sleeping = animal.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
        return sleeping == null || !sleeping.isSleeping();
    }

    public boolean staysPut() {
        return false;
    }

    public boolean canGraze() {
        return false;
    }

    public void eatGrass() {}

    // the eating flag drives the eating / grazing animation (mounts)
    public void setEatingAnimation(boolean eating) {}

    // nearest block within the radius (and 3 blocks up or down) that matches
    @Nullable
    public BlockPos findNearest(int radius, Predicate<BlockPos> matches) {
        BlockPos center = animal.blockPosition();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 3, radius))) {
            if (!matches.test(pos)) continue;
            double dist = pos.distSqr(center);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = pos.immutable();
            }
        }
        return nearest;
    }

    // -- hygiene --

    // 0 when clean, otherwise how dirty (1 and up)
    public int dirtLevel() {
        MobEffectInstance dirty = animal.getEffect(SEEffects.DIRTY.get());
        return dirty == null ? 0 : dirty.getAmplifier() + 1;
    }

    // ticks until it gets dirty (or dirtier)
    public int ticksUntilDirtier() {
        return Math.max(0, ScrapsExtrasCommonConfig.DIRTY_TICK.get() - dirtyTick);
    }

    public boolean showsDirt() {
        return hasHygiene();
    }

    private void tickHygiene() {
        dirtyTick++;
        int dirtyAt = ScrapsExtrasCommonConfig.DIRTY_TICK.get();

        // already dirty: gets dirtier, up to level 5
        if (dirtyTick >= dirtyAt && animal.hasEffect(SEEffects.DIRTY.get())) {
            animal.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                if (cap.isDirty()) {
                    int amp = Objects.requireNonNull(animal.getEffect(SEEffects.DIRTY.get())).getAmplifier();
                    if (amp < 4) {
                        animal.addEffect(new MobEffectInstance(SEEffects.DIRTY.get(), MobEffectInstance.INFINITE_DURATION, amp + 1, false, false));
                    }
                }
            });
        }

        if (dirtyTick >= dirtyAt) {
            animal.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                cap.setDirty(true);
                SyncDirtyLayerPacket.syncToTracking(animal, true);
            });
            addForever(SEEffects.DIRTY.get());
            dirtyTick = 0;
        }
    }

    // -- hurt --

    public void hurt(DamageSource source, float damage) {
        if (!ScrapsExtrasCommonConfig.AILMENT_SYSTEM.get() || !canGetSick()) return;
        RandomSource random = animal.getRandom();

        // abrasions happen sometimes, but they're no big deal
        if (random.nextDouble() <= damage / 10) {
            animal.addEffect(new MobEffectInstance(SEEffects.ABRASION.get(), ScrapsExtrasCommonConfig.INFECTION_TICK.get() + 20, 0, false, false));
        }

        // animals with higher immunity are less likely to get rabies from a bite. this is not realistic.
        // do not go around getting bit by animals even if you've never had the flu. not a good idea
        if (ScrapsExtrasCommonConfig.RABIES.get()) {
            if (source.getEntity() instanceof Animal && random.nextDouble() <= 0.02) {
                addForever(SEEffects.RABIES.get());
            }
            if (source.getEntity() instanceof Animal attacker && attacker.hasEffect(SEEffects.RABIES.get())) {
                addForever(SEEffects.RABIES.get());
            }
        }
    }

    // -- right click --

    @Nullable
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (animal.level().isClientSide) return null;
        ItemStack stack = player.getItemInHand(hand);

        if (hasHygiene() && stack.is(SEItems.BRUSH.get())) {
            dirtyTick = 0;
            animal.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                cap.setDirty(false);
                SyncDirtyLayerPacket.syncToTracking(animal, false); // always make sure this value matches the one above
            });
            if (animal.hasEffect(SEEffects.DIRTY.get())) animal.removeEffect(SEEffects.DIRTY.get());
            animal.playSound(SoundEvents.BRUSH_GENERIC, 0.5f, 1f);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand)); //server side, so the client copy stays in sync
            return done();
        }

        if (stack.is(SEItems.HEARTWORM_MEDICINE.get())) {
            heartwormMedTick = ScrapsExtrasCommonConfig.HEARTWORM_MED_GRACE.get();
            if (animal.hasEffect(SEEffects.HEARTWORMS.get())) animal.removeEffect(SEEffects.HEARTWORMS.get());
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return done();
        }

        return null;
    }

    protected static InteractionResult done() {
        return InteractionResult.sidedSuccess(false);
    }

    // food from the player's hand
    protected void feed(Player player, ItemStack stack, int amount) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
        eatFood(amount);
    }

    // hearty food also heals, and lowers the chance of getting sick for a while
    protected void feedHearty(Player player, ItemStack stack, int amount) {
        feed(player, stack, amount);
        animal.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 12000, 0, false, false));
        animal.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 12000, 0, false, false));
        int before = becomeSickChance;
        becomeSickChance = Math.max(0, becomeSickChance - 25);
        becomeSickChanceMod += becomeSickChance - before;
        sickModDissipateTick = SICK_PERIOD;
    }

    // -- saving --

    public void save(CompoundTag tag) {
        tag.putInt("DirtyTick", dirtyTick);
        tag.putInt("MeanTick", beMeanTick);
        tag.putInt("HungerTick", hungryTick);
        tag.putInt("SickChance", becomeSickChance);
        tag.putInt("SickChanceMod", becomeSickChanceMod);
        tag.putInt("SickTick", sickTick);
        tag.putInt("HeartwormMedTick", heartwormMedTick);
        tag.putBoolean("Hungry", hungry);
    }

    public void load(CompoundTag tag) {
        if (tag.contains("DirtyTick")) dirtyTick = tag.getInt("DirtyTick");
        if (tag.contains("MeanTick")) beMeanTick = tag.getInt("MeanTick");
        if (tag.contains("HungerTick")) hungryTick = tag.getInt("HungerTick");
        if (tag.contains("SickChance")) becomeSickChance = tag.getInt("SickChance");
        if (tag.contains("SickChanceMod")) becomeSickChanceMod = tag.getInt("SickChanceMod");
        if (tag.contains("SickTick")) sickTick = tag.getInt("SickTick");
        if (tag.contains("HeartwormMedTick")) heartwormMedTick = tag.getInt("HeartwormMedTick");
        if (tag.contains("Hungry")) hungry = tag.getBoolean("Hungry");
        oldTrait = TraitConversion.oldTrait(tag);
        if (hungry) hungryTick = safeFeedTick();
    }

    // -- spawning --

    // gives a newly spawned animal its starting immunity and trait (only once)
    public void onSpawn() {
        CompoundTag nbt = animal.getPersistentData();
        if (!nbt.getBoolean("loextras_initialized")) {
            BaseTraitHelper.setBaseTrait(animal, traitsByBreed());
            animal.setHealth(animal.getMaxHealth());
            if (startingImmunity() < 0) {
                BaseImmunityHelper.setBaseImmunity(animal);
            } else {
                ImmunityCapabilityInterface immunityCap = animal.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
                if (immunityCap != null) {
                    immunityCap.setImmunity(startingImmunity());
                    SyncImmunityPacket.syncToTracking(animal, startingImmunity());
                }
            }
            nbt.putBoolean("loextras_initialized", true);
        }
    }

    // -- util --

    public static ResourceLocation lootTable(ResourceLocation tfc, ResourceLocation vanilla, ResourceLocation normal) {
        if (ScrapsExtrasCommonConfig.BUTCHERING.get()) {
            return BuiltInLootTables.EMPTY;
        } else if (ModList.get().isLoaded("tfc")) {
            return tfc;
        } else if (com.dragn0007.dragnlivestock.util.LivestockOverhaulCommonConfig.USE_VANILLA_LOOT.get()) {
            return vanilla;
        }
        return normal;
    }
}

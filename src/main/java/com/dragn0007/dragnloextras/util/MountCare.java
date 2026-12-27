package com.dragn0007.dragnloextras.util;

import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;

import com.dragn0007.dragnlivestock.util.LOTags;
import com.dragn0007.dragnloextras.capabilities.ImmunityCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.SleepingCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.EquineSleepGoal;
import com.dragn0007.dragnloextras.entity.ai.FleeRainGoal;
import com.dragn0007.dragnloextras.entity.ai.SeekFoodGoal;
import com.dragn0007.dragnloextras.entity.ai.SleepGoal;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.items.custom.HalterItem;
import com.dragn0007.dragnloextras.items.custom.TurnoutBlanketItem;
import com.dragn0007.dragnloextras.network.SyncDirtyLayerPacket;
import com.dragn0007.dragnloextras.network.SyncHalterColorPacket;
import com.dragn0007.dragnloextras.network.SyncHalterLayerPacket;
import com.dragn0007.dragnloextras.network.SyncImmunityPacket;
import com.dragn0007.dragnloextras.util.impls.ISleepAsLeaderHolder;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fml.ModList;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;
import java.util.Objects;

// The care system shared by mounts (donkeys, mules, caribou, camels...):
// hunger (with grazing and feed troughs, see SeekFoodGoal), hygiene, meanness, sickness and its ailments,
// and the items used to look after them.
// Each mount's mixin keeps one MountCare and calls it from its own tick, hurt, mobInteract, save and load.
public class MountCare {

    // traits that can differ between mount types
    // traitsByBreed: the starting trait leans toward the breed (horses).
    // startingImmunity: -1 rolls a random one; anything else is a fixed starting immunity (unicorns: 100).
    public record Profile(SoundEvent eatSound, boolean halters, boolean rainRot, boolean traitsByBreed, int startingImmunity) {
    }

    public static final Profile HORSE = new Profile(SoundEvents.HORSE_EAT, true, true, true, -1);
    public static final Profile UNICORN = new Profile(SoundEvents.HORSE_EAT, true, true, false, 100);
    public static final Profile DONKEY = new Profile(SoundEvents.HORSE_EAT, true, true, false, -1);
    public static final Profile MULE = new Profile(SoundEvents.HORSE_EAT, true, true, false, -1);
    public static final Profile CARIBOU = new Profile(SoundEvents.CAMEL_EAT, true, true, false, -1);
    public static final Profile CAMEL = new Profile(SoundEvents.CAMEL_EAT, false, false, false, -1);

    // sick check timer (3x a minecraft day)
    private static final int SICK_PERIOD = 72000;

    // hunger meter ( 100 = full, 0 = hungry)
    public static final int FULL = 100;

    // DragN: set me to true once you add a graze animation to the files ("_graze.png")
    public static final boolean GRAZE_ANIMATION_READY = false;

    private final AbstractOMount mount;
    private final Profile profile;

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
    public int saddleSoreTick;
    public int rainRotTick;
    public int heartwormMedTick;
    public int hoofPickTick;
    // true while SeekFoodGoal is taking it to food; allows eating to temporarily override herd following for horses (otherwise they'll starve themselves)
    public boolean seekingFood = false;

    public MountCare(AbstractOMount mount, Profile profile) {
        this.mount = mount;
        this.profile = profile;
        RandomSource random = mount.getRandom();
        this.beMeanTargetTick = random.nextInt(24000) + 1200;
        this.becomeSickRand = random.nextInt(100);
    }

    // sickness checks
    private boolean canGetSick() {
        return becomeSickRand <= becomeSickChance;
    }

    private boolean sickCheckDue() {
        return sickTick >= SICK_PERIOD && canGetSick();
    }

    private void addForever(MobEffect effect) {
        mount.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, false, false));
    }

    // -- goals --

    public void addGoals(GoalSelector goals) {
        // horses (and unicorns) sleep with their herd; other mounts sleep on their own
        goals.addGoal(0, mount instanceof OHorse horse ? new EquineSleepGoal(horse) : new SleepGoal(mount));
        goals.addGoal(1, new FleeRainGoal(mount, 1.2F));
        goals.addGoal(3, new SeekFoodGoal(mount, this, 1.0));
        // rabid animals attack
        goals.addGoal(1, new NearestAttackableTargetGoal<>(mount, LivingEntity.class, 10, true, false, entity ->
                isAttackTarget(entity) && !mount.isBaby() && mount.hasEffect(SEEffects.RABIES.get())));
        // mean animals attack once their mean timer is up
        goals.addGoal(1, new NearestAttackableTargetGoal<>(mount, LivingEntity.class, 10, true, false, entity ->
                isAttackTarget(entity) && !mount.isBaby() && mount.hasEffect(SEEffects.MEAN.get()) && beMeanTick >= beMeanTargetTick));
    }

    private static boolean isAttackTarget(LivingEntity entity) {
        return entity instanceof Player || entity instanceof Villager || entity instanceof Animal;
    }

    // -- tick --

    public void tick(GoalSelector goals) {
        if (!mount.level().isClientSide) {
            if (ScrapsExtrasCommonConfig.SLEEPING.get()) {
                SleepingCapabilityInterface sleepingCap = mount.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
                if (sleepingCap != null && sleepingCap.isSleeping()) {
                    goals.getAvailableGoals().removeIf(goal -> goal.getGoal() instanceof LookAtPlayerGoal);
                }
            }

            if (mount.isTamed()) {
                if (ScrapsExtrasCommonConfig.AILMENT_SYSTEM.get()) tickAilments();
                if (ScrapsExtrasCommonConfig.FEEDING_SYSTEM.get()) tickHunger();
                if (ScrapsExtrasCommonConfig.HYGIENE_SYSTEM.get()) tickHygiene();
            }
        }

        TraitCapabilityInterface traitCap = mount.getCapability(SECapabilities.TRAIT_CAPABILITY).orElse(null);
        if (ScrapsExtrasCommonConfig.TRAITS_SYSTEM.get() && mount.hasEffect(SEEffects.MEAN.get()) && traitCap.getTrait() == 12) {
            beMeanTick++;
            if (beMeanTick >= beMeanTargetTick) {
                beMeanTick = 0;
            }
        }
    }

    // -- ailments --

    private void tickAilments() {
        RandomSource random = mount.getRandom();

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

        // catching things from nearby animals
        AABB searchBox = mount.getBoundingBox().inflate(5.0);
        List<LivingEntity> nearby = mount.level().getEntitiesOfClass(LivingEntity.class, searchBox);
        for (LivingEntity target : nearby) {
            if (target == mount) continue;
            if (random.nextDouble() <= 0.001) {
                catchFrom(target, SEEffects.MANGE.get());
                catchFrom(target, SEEffects.BOTFLY_INFESTATION.get());
                catchFrom(target, SEEffects.FLEA_INFESTATION.get());
                catchFrom(target, SEEffects.RINGWORM.get());
                catchFrom(target, SEEffects.RABIES.get());
            }
        }

        // ailments that can start on their own
        if (ScrapsExtrasCommonConfig.EAR_INFECTION.get()) maybeGetSick(SEEffects.EAR_INFECTION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.MANGE.get()) maybeGetSick(SEEffects.MANGE.get(), 0.03);
        if (ScrapsExtrasCommonConfig.BOTFLY_INFESTATION.get()) maybeGetSick(SEEffects.BOTFLY_INFESTATION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.FLEA_INFESTATION.get()) maybeGetSick(SEEffects.FLEA_INFESTATION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.RINGWORM.get()) maybeGetSick(SEEffects.RINGWORM.get(), 0.03);

        // heartworm medicine and hoof picking protect for a while
        if (ScrapsExtrasCommonConfig.HEARTWORMS.get()) {
            if (heartwormMedTick >= 0) heartwormMedTick--;
            if (heartwormMedTick < ScrapsExtrasCommonConfig.HEARTWORM_MED_GRACE.get())
                maybeGetSick(SEEffects.HEARTWORMS.get(), 0.02);
        }
        if (ScrapsExtrasCommonConfig.HOOF_ABSCESS.get()) {
            if (hoofPickTick >= 0) hoofPickTick--;
            if (hoofPickTick < ScrapsExtrasCommonConfig.HOOF_PICK_GRACE.get())
                maybeGetSick(SEEffects.HOOF_ABSCESS.get(), 0.50);
        }

        // the sick check above has had its chance; start the next period
        if (sickCheckDue()) {
            sickTick = 0;
        }

        // saddle sores: from a saddle worn without a saddle pad
        if (ScrapsExtrasCommonConfig.SADDLE_SORE.get()) {
            boolean hasSaddlePad = mount.getDecorItem().is(LOTags.Items.DECOR_FOR_O_MOUNTS);
            if (mount.isSaddled() && !hasSaddlePad) {
                saddleSoreTick++;
                if (saddleSoreTick >= 24000) {
                    if (random.nextDouble() <= 0.75) {
                        mount.addEffect(new MobEffectInstance(SEEffects.SADDLE_SORE.get(), 48000, 0, false, false));
                    }
                    saddleSoreTick = 0;
                }
            } else {
                saddleSoreTick = 0;
            }
        }

        // rain rot: from standing out in the rain without a turnout blanket
        if (profile.rainRot() && ScrapsExtrasCommonConfig.RAIN_ROT.get()) {
            if (mount.level().isRaining() && mount.level().canSeeSky(mount.blockPosition())) {
                rainRotTick++;
                if (rainRotTick >= (random.nextInt(3000) + 12000)) {
                    if (random.nextDouble() <= 0.75 && !(mount.getArmor().getItem() instanceof TurnoutBlanketItem)) {
                        addForever(SEEffects.RAIN_ROT.get());
                    }
                    rainRotTick = 0;
                }
            } else {
                rainRotTick = 0;
            }
        }
    }

    private void catchFrom(LivingEntity target, MobEffect effect) {
        if (target.hasEffect(effect) && canGetSick()) addForever(effect);
    }

    private void maybeGetSick(MobEffect effect, double chance) {
        if (sickCheckDue() && mount.getRandom().nextDouble() <= chance) addForever(effect);
    }

    // -- hunger --

    private static int feedTick() {
        return Math.max(1, ScrapsExtrasCommonConfig.HORSE_FEED_TICK.get());
    }

    public int fullness() {
        return Math.max(0, FULL - (int) ((long) hungryTick * FULL / feedTick()));
    }

    private void setFullness(int fullness) {
        hungryTick = (int) ((long) (FULL - fullness) * feedTick() / FULL);
        if (fullness > 0 && hungry) {
            hungry = false;
            if (mount.hasEffect(SEEffects.HUNGER.get())) mount.removeEffect(SEEffects.HUNGER.get());
        }
    }

    private void tickHunger() {
        if (hungry) return;
        hungryTick++;
        if (hungryTick >= feedTick()) {
            hungryTick = feedTick();
            hungry = true;
            addForever(SEEffects.HUNGER.get());
        }
    }

    public boolean wantsFood() {
        return mount.isTamed() && fullness() <= ScrapsExtrasCommonConfig.SEEK_FOOD_BELOW.get();
    }

    public boolean canGraze() {
        return fullness() < ScrapsExtrasCommonConfig.GRASS_FILL_LIMIT.get();
    }

    public void eatGrass() {
        if (!canGraze()) return;
        setFullness(Math.min(ScrapsExtrasCommonConfig.GRASS_FILL_LIMIT.get(), fullness() + ScrapsExtrasCommonConfig.GRASS_FILL.get()));
        mount.playSound(profile.eatSound(), 0.5F, 1F);
    }

    public int roomForGrain() {
        return FULL - fullness();
    }

    public void eatGrain(int amount) {
        setFullness(Math.min(FULL, fullness() + amount));
        mount.playSound(profile.eatSound(), 0.5F, 1F);
    }

    // -- hygiene --

    // 0 when clean, otherwise increasingly dirty
    public int dirtLevel() {
        MobEffectInstance dirty = mount.getEffect(SEEffects.DIRTY.get());
        return dirty == null ? 0 : dirty.getAmplifier() + 1;
    }

    public int ticksUntilDirtier() {
        return Math.max(0, ScrapsExtrasCommonConfig.DIRTY_TICK.get() - dirtyTick);
    }

    private void tickHygiene() {
        dirtyTick++;
        int dirtyAt = ScrapsExtrasCommonConfig.DIRTY_TICK.get();

        if (dirtyTick >= dirtyAt && mount.hasEffect(SEEffects.DIRTY.get())) {
            mount.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                if (cap.isDirty()) {
                    int amp = Objects.requireNonNull(mount.getEffect(SEEffects.DIRTY.get())).getAmplifier();
                    if (amp < 4) {
                        mount.addEffect(new MobEffectInstance(SEEffects.DIRTY.get(), MobEffectInstance.INFINITE_DURATION, amp + 1, false, false));
                    }
                }
            });
        }

        if (dirtyTick >= dirtyAt) {
            mount.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                cap.setDirty(true);
                SyncDirtyLayerPacket.syncToTracking(mount, true);
            });
            addForever(SEEffects.DIRTY.get());
            dirtyTick = 0;
        }
    }

    // -- hurt --

    public void hurt(DamageSource source, float damage) {
        if (!ScrapsExtrasCommonConfig.AILMENT_SYSTEM.get() || !canGetSick()) return;
        RandomSource random = mount.getRandom();

        // abrasions happen sometimes, but they're no big deal
        if (random.nextDouble() <= damage / 10) {
            mount.addEffect(new MobEffectInstance(SEEffects.ABRASION.get(), ScrapsExtrasCommonConfig.INFECTION_TICK.get() + 20, 0, false, false));
        }

        // animals with higher immunity are less likely to get rabies from a bite. this is not realistic.
        // do not go around getting bit by animals even if you've never had the flu. not a good idea
        if (ScrapsExtrasCommonConfig.RABIES.get()) {
            if (source.getEntity() instanceof Animal && random.nextDouble() <= 0.02) {
                addForever(SEEffects.RABIES.get());
            }
            if (source.getEntity() instanceof Animal animal && animal.hasEffect(SEEffects.RABIES.get())) {
                addForever(SEEffects.RABIES.get());
            }
        }
    }

    // -- right-click --

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (mount.level().isClientSide) return null;
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult done = InteractionResult.sidedSuccess(false);

        if (stack.is(SEItems.BRUSH.get())) {
            dirtyTick = 0;
            mount.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                cap.setDirty(false);
                SyncDirtyLayerPacket.syncToTracking(mount, false); // always make sure this value matches the one above
            });
            if (mount.hasEffect(SEEffects.DIRTY.get())) mount.removeEffect(SEEffects.DIRTY.get());
            mount.playSound(SoundEvents.BRUSH_GENERIC, 0.5f, 1f);
            return done;
        }

        if (stack.is(SEItems.GRAIN_FEED.get())) {
            feed(player, stack, ScrapsExtrasCommonConfig.GRAIN_FEED_FILL.get());
            return done;
        } else if (stack.is(SEItems.HEARTY_GRAIN_FEED.get())) {
            feed(player, stack, ScrapsExtrasCommonConfig.HEARTY_GRAIN_FEED_FILL.get());
            mount.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 12000, 0, false, false));
            mount.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 12000, 0, false, false));
            becomeSickChanceMod = becomeSickChanceMod - 25;
            becomeSickChance = Math.max(0, becomeSickChanceMod);
            return done;
        }

        if (stack.is(SEItems.HEARTWORM_MEDICINE.get())) {
            heartwormMedTick = ScrapsExtrasCommonConfig.HEARTWORM_MED_GRACE.get();
            return done;
        }

        if (stack.is(SEItems.HOOF_PICK.get())) {
            hoofPickTick = ScrapsExtrasCommonConfig.HOOF_PICK_GRACE.get();
            return done;
        }

        if (profile.halters() && stack.getItem() instanceof HalterItem halterItem) {
            mount.getCapability(SECapabilities.HALTER_CAPABILITY).ifPresent(cap -> {
                cap.setHaltered(true);
                SyncHalterLayerPacket.syncToTracking(mount, true);
            });
            DyeColor color = halterItem.getDyeColor();
            mount.getCapability(SECapabilities.HALTER_COLOR_CAPABILITY).ifPresent(cap -> {
                cap.setHalterColor(color);
                SyncHalterColorPacket.syncToTracking(mount, color);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            });
            return InteractionResult.SUCCESS;
        }

        return null;
    }

    // grain from player's hand
    private void feed(Player player, ItemStack stack, int amount) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
        eatGrain(amount);
    }

    // shift + shears to remove hair flowers
    public void shear(Player player, ItemStack stack) {
        if (!profile.halters() || mount.level().isClientSide || !stack.is(Items.SHEARS) || !player.isShiftKeyDown()) return;
        if (mount.isEquine(mount)) {
            mount.setFlowerType(0);
            mount.setFlowerItem(Items.AIR.getDefaultInstance());
        }
    }

    // -- saving --

    public void save(CompoundTag tag) {
        tag.putInt("DirtyTick", dirtyTick);
        tag.putInt("MeanTick", beMeanTick);
        tag.putInt("HungerTick", hungryTick);
        tag.putInt("SickChance", becomeSickChance);
        tag.putInt("SickChanceMod", becomeSickChanceMod);
        tag.putInt("SickTick", sickTick);
        tag.putInt("SaddleSoreTick", saddleSoreTick);
        if (profile.rainRot()) tag.putInt("RainRotTick", rainRotTick);
        tag.putInt("HeartwormMedTick", heartwormMedTick);
        tag.putInt("HoofPickTick", hoofPickTick);
        tag.putBoolean("Hungry", hungry);
    }

    public void load(CompoundTag tag) {
        if (tag.contains("DirtyTick")) dirtyTick = tag.getInt("DirtyTick");
        if (tag.contains("MeanTick")) beMeanTick = tag.getInt("MeanTick");
        if (tag.contains("HungerTick")) hungryTick = tag.getInt("HungerTick");
        if (tag.contains("SickChance")) becomeSickChance = tag.getInt("SickChance");
        if (tag.contains("SickChanceMod")) becomeSickChanceMod = tag.getInt("SickChanceMod");
        if (tag.contains("SickTick")) sickTick = tag.getInt("SickTick");
        if (tag.contains("SaddleSoreTick")) saddleSoreTick = tag.getInt("SaddleSoreTick");
        if (tag.contains("RainRotTick")) rainRotTick = tag.getInt("RainRotTick");
        if (tag.contains("HeartwormMedTick")) heartwormMedTick = tag.getInt("HeartwormMedTick");
        if (tag.contains("HoofPickTick")) hoofPickTick = tag.getInt("HoofPickTick");
        if (tag.contains("Hungry")) hungry = tag.getBoolean("Hungry");
        // older saves reset the counter to 0 when the mount got hungry; a hungry mount's meter is empty
        if (hungry) hungryTick = feedTick();
    }

    // -- spawning --

    // gives a newly spawned mount its starting immunity and trait (only once)
    public void onSpawn() {
        CompoundTag nbt = mount.getPersistentData();
        if (!nbt.getBoolean("loextras_initialized")) {
            if (profile.startingImmunity() < 0) {
                BaseImmunityHelper.setBaseImmunity(mount);
            } else {
                ImmunityCapabilityInterface immunityCap = mount.getCapability(SECapabilities.IMMUNITY_CAPABILITY).orElse(null);
                if (immunityCap != null) {
                    immunityCap.setImmunity(profile.startingImmunity());
                    SyncImmunityPacket.syncToTracking(mount, profile.startingImmunity());
                }
            }
            BaseTraitHelper.setBaseTrait(mount, profile.traitsByBreed());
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

    private static boolean isSleepingAsLeader(AbstractOMount mount) {
        return mount instanceof ISleepAsLeaderHolder leader && leader.isSleepingAsLeader();
    }

    private static boolean isMoving(AbstractOMount mount) {
        double x = mount.getX() - mount.xo;
        double z = mount.getZ() - mount.zo;
        return (x * x + z * z) > 0.0001;
    }

    public static <T extends GeoAnimatable> PlayState sleepAnimation(AbstractOMount mount, AnimationState<T> state) {
        AnimationController<T> controller = state.getController();
        SleepingCapabilityInterface sleepingCap = mount.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);

        if (!mount.isVehicle() && !isMoving(mount) && !mount.isGroundTied() && sleepingCap != null && sleepingCap.isSleeping()) {
            controller.setAnimation(RawAnimation.begin().then(isSleepingAsLeader(mount) ? "relax" : "sleep", Animation.LoopType.LOOP));
            controller.setAnimation(RawAnimation.begin().then("sleep", Animation.LoopType.LOOP));
            controller.setAnimationSpeed(1.0);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    // grazing: plays while the mount is eating (see SeekFoodGoal). Waiting on the animation itself.
    public static <T extends GeoAnimatable> PlayState grazeAnimation(AbstractOMount mount, AnimationState<T> state) {
        if (GRAZE_ANIMATION_READY && mount.isEating()) {
            state.getController().setAnimation(RawAnimation.begin().then("graze", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    public static <T extends GeoAnimatable> PlayState swimAnimation(AbstractOMount mount, AnimationState<T> state) {
        AnimationController<T> controller = state.getController();
        double animationSpeed = Math.max(0.1, mount.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));

        if (mount.isInWater() && !mount.onGround()) {
            controller.setAnimation(RawAnimation.begin().then("swim", Animation.LoopType.LOOP));
            double weight = isMoving(mount) ? 0.65 : 0.60;
            controller.setAnimationSpeed(Math.max(0.1, weight * controller.getAnimationSpeed() + animationSpeed));
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

}
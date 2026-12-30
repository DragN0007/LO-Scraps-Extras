package com.dragn0007.dragnloextras.util.care;

import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnlivestock.util.LOTags;
import com.dragn0007.dragnloextras.blocks.custom.FeedTroughBlock;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.SleepingCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.EquineSleepGoal;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.items.custom.HalterItem;
import com.dragn0007.dragnloextras.items.custom.TurnoutBlanketItem;
import com.dragn0007.dragnloextras.network.SyncHalterColorPacket;
import com.dragn0007.dragnloextras.network.SyncHalterLayerPacket;
import com.dragn0007.dragnloextras.util.SETags;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import com.dragn0007.dragnloextras.util.impls.ISleepAsLeaderHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import javax.annotation.Nullable;


// The care system for mounts (horses, unicorns, donkeys, mules, caribou, camels).

// The shared parts (hunger, hygiene, sickness, saving...) are in AnimalCare; this adds what only mounts have:
// grain feed and troughs, grazing, halters, hoof picks, hair flowers, saddle sores and rain rot.
public class MountCare extends AnimalCare {

    public record Profile(SoundEvent eatSound, boolean halters, boolean rainRot, boolean traitsByBreed,
                          int startingImmunity) {
    }

    public static final Profile HORSE = new Profile(SoundEvents.HORSE_EAT, true, true, true, -1);
    public static final Profile UNICORN = new Profile(SoundEvents.HORSE_EAT, true, true, false, 100);
    public static final Profile DONKEY = new Profile(SoundEvents.HORSE_EAT, true, true, false, -1);
    public static final Profile MULE = new Profile(SoundEvents.HORSE_EAT, true, true, false, -1);
    public static final Profile CARIBOU = new Profile(SoundEvents.CAMEL_EAT, true, true, false, -1);
    public static final Profile CAMEL = new Profile(SoundEvents.CAMEL_EAT, false, false, false, -1);

    // DragN: set me to true once you add a graze animation to the files ("_graze.png")
    public static final boolean GRAZE_ANIMATION_READY = false;

    private final AbstractOMount mount;
    private final Profile profile;

    public int saddleSoreTick;
    public int rainRotTick;
    public int hoofPickTick;

    public MountCare(AbstractOMount mount, Profile profile) {
        super(mount);
        this.mount = mount;
        this.profile = profile;
    }

    // -- animal care --
    @Override
    public boolean isTamed() {
        return mount.isTamed();
    }

    @Override
    protected int feedTick() {
        return ScrapsExtrasCommonConfig.HORSE_FEED_TICK.get();
    }

    @Override
    protected boolean needsFood() {
        return ScrapsExtrasCommonConfig.HORSE_FOOD.get();
    }

    @Override
    protected boolean hasHygiene() {
        return true;
    }

    @Override
    protected SoundEvent eatSound() {
        return profile.eatSound();
    }

    @Override
    protected boolean traitsByBreed() {
        return profile.traitsByBreed();
    }

    @Override
    protected int startingImmunity() {
        return profile.startingImmunity();
    }

    // horses (and unicorns) sleep with their herd; other mounts sleep on their own
    @Override
    protected Goal createSleepGoal() {
        return mount instanceof OHorse horse ? new EquineSleepGoal(horse) : super.createSleepGoal();
    }

    @Override
    protected boolean isRestingAsLeader() {
        return isSleepingAsLeader(mount);
    }

    // -- ailments --

    @Override
    protected MobEffect[] contagious() {
        return new MobEffect[]{SEEffects.MANGE.get(), SEEffects.BOTFLY_INFESTATION.get(), SEEffects.FLEA_INFESTATION.get(),
                SEEffects.RINGWORM.get(), SEEffects.RABIES.get()};
    }

    @Override
    protected void rollAilments() {
        if (ScrapsExtrasCommonConfig.EAR_INFECTION.get()) maybeGetSick(SEEffects.EAR_INFECTION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.MANGE.get()) maybeGetSick(SEEffects.MANGE.get(), 0.03);
        if (ScrapsExtrasCommonConfig.BOTFLY_INFESTATION.get()) maybeGetSick(SEEffects.BOTFLY_INFESTATION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.FLEA_INFESTATION.get()) maybeGetSick(SEEffects.FLEA_INFESTATION.get(), 0.05);
        if (ScrapsExtrasCommonConfig.RINGWORM.get()) maybeGetSick(SEEffects.RINGWORM.get(), 0.03);
        tickHeartworms(0.02);

        // hoof picking protects for a while
        if (ScrapsExtrasCommonConfig.HOOF_ABSCESS.get()) {
            if (hoofPickTick > 0) hoofPickTick--;
            if (hoofPickTick <= 0)
                maybeGetSick(SEEffects.HOOF_ABSCESS.get(), 0.10);
        }
    }

    @Override
    protected void tickConditions() {
    RandomSource random = mount.getRandom();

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

        // -- food --

        @Override
        public int foodIn(BlockState state) {
            return state.is(SETags.Blocks.FEED_TROUGHS) && state.getBlock() instanceof FeedTroughBlock trough ? trough.getFoodAmount(state) : 0;
        }

        @Override
        protected BlockState withFood(BlockState state, int amount) {
            return state.setValue(FeedTroughBlock.FOOD_AMOUNT, amount).setValue(FeedTroughBlock.FEED, amount > 0);
        }

        @Override
        public int feederSearchRadius() {
            return ScrapsExtrasCommonConfig.TROUGH_SEARCH_RADIUS.get();
        }

        @Override
        public boolean canGoForFood() {
            if (!super.canGoForFood()) return false;
            if (mount.isGroundTied() && !ScrapsExtrasCommonConfig.GRAZE_WHILE_GROUND_TIED.get()) return false;
            return !(mount instanceof IReinsHolder reins && reins.scrapsExtras$isHeldByReins());
        }

        // ground-tied: only eats what it can already reach
        @Override
        public boolean staysPut() {
            return mount.isGroundTied();
        }

        // there's room for grass
        @Override
        public boolean canGraze() {
            return ScrapsExtrasCommonConfig.GRAZING.get() && fullness() < ScrapsExtrasCommonConfig.GRASS_FILL_LIMIT.get();
        }

        @Override
        public void eatGrass() {
            if (!canGraze()) return;
            setFullness(Math.min(ScrapsExtrasCommonConfig.GRASS_FILL_LIMIT.get(), fullness() + ScrapsExtrasCommonConfig.GRASS_FILL.get()));
            mount.playSound(eatSound(), 0.5F, 1F);
        }

        @Override
        public void setEatingAnimation(boolean eating) {
            mount.setEating(eating);
        }

        // -- right-click --

        @Nullable
        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            InteractionResult shared = super.interact(player, hand);
            if (shared != null || mount.level().isClientSide) return shared;
            ItemStack stack = player.getItemInHand(hand);

            if (stack.is(SEItems.GRAIN_FEED.get())) {
                feed(player, stack, ScrapsExtrasCommonConfig.GRAIN_FEED_FILL.get());
                return done();
            } else if (stack.is(SEItems.HEARTY_GRAIN_FEED.get())) {
                feedHearty(player, stack, ScrapsExtrasCommonConfig.HEARTY_GRAIN_FEED_FILL.get());
                return done();
            }

            if (stack.is(SEItems.HOOF_PICK.get())) {
                hoofPickTick = ScrapsExtrasCommonConfig.HOOF_PICK_GRACE.get();
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand)); //server side, so the client copy stays in sync
                return done();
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

        // shift + shears: clear hair flowers
        public void shear(Player player, ItemStack stack) {
            if (!profile.halters() || mount.level().isClientSide || !stack.is(Items.SHEARS) || !player.isShiftKeyDown())
                return;
            if (mount.isEquine(mount)) {
                mount.setFlowerType(0);
                mount.setFlowerItem(Items.AIR.getDefaultInstance());
            }
        }

        // -- saving --

        @Override
        public void save(CompoundTag tag) {
            super.save(tag);
            tag.putInt("SaddleSoreTick", saddleSoreTick);
            if (profile.rainRot()) tag.putInt("RainRotTick", rainRotTick);
            tag.putInt("HoofPickTick", hoofPickTick);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            if (tag.contains("SaddleSoreTick")) saddleSoreTick = tag.getInt("SaddleSoreTick");
            if (tag.contains("RainRotTick")) rainRotTick = tag.getInt("RainRotTick");
            if (tag.contains("HoofPickTick")) hoofPickTick = tag.getInt("HoofPickTick");
        }

        // -- animations --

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
                // a herd leader stays awake and relaxes while the herd sleeps
                controller.setAnimation(RawAnimation.begin().then(isSleepingAsLeader(mount) ? "relax" : "sleep", Animation.LoopType.LOOP));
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

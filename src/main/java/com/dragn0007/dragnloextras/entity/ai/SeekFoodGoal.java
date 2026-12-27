package com.dragn0007.dragnloextras.entity.ai;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.blocks.custom.FeedTroughBlock;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.SleepingCapabilityInterface;
import com.dragn0007.dragnloextras.util.MountCare;
import com.dragn0007.dragnloextras.util.SETags;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// search radius, graze chance & eating time are in the config
// will prefer grain over grass, but will occasionally graze when grass is nearby
public class SeekFoodGoal extends Goal {

    // how far up/down it looks for food
    private static final int VERTICAL_RANGE = 3;
    // troughs: measured from the edge of its body (hitbox), so it works for mounts of any size
    private static final double TROUGH_REACH = 1.0;
    // a big mount can't always get right up to a solid block, so its path to a trough may end up to 2 blocks away
    private static final int TROUGH_PATH_ACCURACY = 2;
    // DEBUG: prints what happens on the way to a trough. Set to false once troughs work.
    private static final boolean DEBUG_TROUGH = true;
    private static final double GRASS_REACH = 1.5;
    // gives up if it can't get there fast enough (10 sec)
    private static final int GIVE_UP_TICKS = 200;

    private enum Food { GRAIN, GRASS }

    private final AbstractOMount mount;
    private final MountCare care;
    private final double speed;
    @Nullable private BlockPos target;
    private Food food;
    private int travelTicks;
    private int eatTicks;

    public SeekFoodGoal(AbstractOMount mount, MountCare care, double speed) {
        this.mount = mount;
        this.care = care;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!ScrapsExtrasCommonConfig.FEEDING_SYSTEM.get() || !care.wantsFood()) return false;
        if (!isFreeToEat()) return false;
        // don't search every single tick
        if (mount.getRandom().nextInt(reducedTickDelay(40)) != 0) return false;
        return pickTarget();
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && isFreeToEat() && (eatTicks > 0 || travelTicks < GIVE_UP_TICKS) && isStillFood(target);
    }

    @Override
    public void start() {
        care.seekingFood = true;
        travelTicks = 0;
        eatTicks = 0;
        moveToTarget();
    }

    @Override
    public void stop() {
        if (DEBUG_TROUGH && food == Food.GRAIN && target != null && eatTicks == 0) System.out.println("[SeekFood] gave up on the trough at " + target.toShortString());
        care.seekingFood = false;
        target = null;
        eatTicks = 0;
        mount.setEating(false);
        mount.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (target == null) return;
        mount.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);

        // eating: stand still, then take bite
        if (eatTicks > 0) {
            eatTicks--;
            if (eatTicks == 0) {
                eat();
                // grazing
                if (food == Food.GRASS && care.canGraze() && pickNextGrass()) {
                    travelTicks = 0;
                    moveToTarget();
                } else {
                    target = null;
                }
            }
            return;
        }

        travelTicks++;
        if (isCloseEnough()) {
            mount.getNavigation().stop();
            mount.setEating(true);
            eatTicks = ScrapsExtrasCommonConfig.EATING_TIME.get();
        } else if (travelTicks % 20 == 0) {
            moveToTarget();
        }
    }

    // -- choosing food --

    private boolean pickTarget() {
        if (mount.isGroundTied()) {
            food = Food.GRASS;
            return pickNextGrass();
        }
        BlockPos trough = ScrapsExtrasCommonConfig.SEEK_FOOD.get() ? findNearest(ScrapsExtrasCommonConfig.TROUGH_SEARCH_RADIUS.get(), this::isTroughWithFeed) : null;
        BlockPos grass = ScrapsExtrasCommonConfig.GRAZING.get() && care.canGraze() ? findNearest(ScrapsExtrasCommonConfig.GRASS_SEARCH_RADIUS.get(), this::isEdibleGrass) : null;

        if (trough != null && (grass == null || mount.getRandom().nextInt(100) >= ScrapsExtrasCommonConfig.GRAZE_ANYWAY_CHANCE.get())) {
            target = trough;
            food = Food.GRAIN;
        } else if (grass != null) {
            target = grass;
            food = Food.GRASS;
        } else {
            target = null;
        }
        return target != null;
    }

    private boolean pickNextGrass() {
        if (!ScrapsExtrasCommonConfig.GRAZING.get() || !care.canGraze()) {
            target = null;
        } else if (mount.isGroundTied()) {
            target = findNearest(1, pos -> isEdibleGrass(pos) && isCloseEnough(pos));
        } else {
            target = findNearest(ScrapsExtrasCommonConfig.GRASS_SEARCH_RADIUS.get(), this::isEdibleGrass);
        }
        return target != null;
    }

    @Nullable
    private BlockPos findNearest(int radius, java.util.function.Predicate<BlockPos> isFood) {
        BlockPos center = mount.blockPosition();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -VERTICAL_RANGE, -radius), center.offset(radius, VERTICAL_RANGE, radius))) {
            if (!isFood.test(pos)) continue;
            double dist = pos.distSqr(center);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = pos.immutable();
            }
        }
        return nearest;
    }

    private boolean isStillFood(BlockPos pos) {
        return food == Food.GRAIN ? isTroughWithFeed(pos) : isEdibleGrass(pos);
    }

    private boolean isTroughWithFeed(BlockPos pos) {
        BlockState state = mount.level().getBlockState(pos);
        return state.is(SETags.Blocks.FEED_TROUGHS) && state.getBlock() instanceof FeedTroughBlock trough && trough.getFoodAmount(state) > 0;
    }

    // a grass block with room to stand on it
    private boolean isEdibleGrass(BlockPos pos) {
        Level level = mount.level();
        return level.getBlockState(pos).is(SETags.Blocks.EDIBLE_GRASS)
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    // -- moving & eating --

    private boolean isFreeToEat() {
        if (mount.isVehicle()) return false;
        if (mount.isGroundTied() && !ScrapsExtrasCommonConfig.GRAZE_WHILE_GROUND_TIED.get()) return false;
        if (mount instanceof IReinsHolder reins && reins.scrapsExtras$isHeldByReins()) return false;
        SleepingCapabilityInterface sleeping = mount.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
        return sleeping == null || !sleeping.isSleeping();
    }

    private void moveToTarget() {
        if (mount.isGroundTied()) return; // ground-tied: only eats what it can already reach
        if (food == Food.GRAIN) {
            // trough: the trough is solid, so ask for a path that ends near it
            Path path = mount.getNavigation().createPath(target, TROUGH_PATH_ACCURACY);
            if (DEBUG_TROUGH && path == null) System.out.println("[SeekFood] no path to the trough at " + target.toShortString());
            mount.getNavigation().moveTo(path, speed);
        } else {
            // grass: walk onto it
            mount.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 1, target.getZ() + 0.5, speed);
        }
    }

    private boolean isCloseEnough() {
        return isCloseEnough(target);
    }

    private boolean isCloseEnough(BlockPos pos) {
        if (food == Food.GRAIN) {
            // its body is within reach of the trough
            return mount.getBoundingBox().inflate(TROUGH_REACH).intersects(new AABB(pos));
        }
        return mount.position().distanceToSqr(Vec3.atBottomCenterOf(pos.above())) <= GRASS_REACH * GRASS_REACH;
    }

    private void eat() {
        mount.setEating(false);
        Level level = mount.level();
        if (food == Food.GRAIN) {
            BlockState state = level.getBlockState(target);
            if (state.getBlock() instanceof FeedTroughBlock trough) {
                int eaten = Math.min(trough.getFoodAmount(state), care.roomForGrain());
                int feed = trough.getFoodAmount(state) - eaten;
                level.setBlockAndUpdate(target, state.setValue(FeedTroughBlock.FOOD_AMOUNT, feed).setValue(FeedTroughBlock.FEED, feed > 0));
                care.eatGrain(eaten);
                if (DEBUG_TROUGH) System.out.println("[SeekFood] ate " + eaten + " from the trough, " + feed + " left");
            }
        } else {
            eatGrass(level);
            care.eatGrass();
        }
    }

    // like a sheep: eat the plant on top if there is one, otherwise the grass block turns to dirt
    // blocks only change when mob griefing is allowed
    private void eatGrass(Level level) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, mount)) return;
        BlockPos above = target.above();
        BlockState plant = level.getBlockState(above);
        if (plant.is(Blocks.GRASS) || plant.is(Blocks.FERN) || plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.LARGE_FERN)) {
            level.destroyBlock(above, false);
        } else if (level.getBlockState(target).is(Blocks.GRASS_BLOCK)) {
            level.levelEvent(2001, target, net.minecraft.world.level.block.Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()));
            level.setBlock(target, Blocks.DIRT.defaultBlockState(), 2);
        }
    }
}

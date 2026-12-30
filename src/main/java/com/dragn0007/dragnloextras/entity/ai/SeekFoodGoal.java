package com.dragn0007.dragnloextras.entity.ai;

import com.dragn0007.dragnloextras.util.SETags;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.care.AnimalCare;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

    // how close it needs to be to eat. Feeders are measured from the edge of its body, so it works for any size.
    private static final double FEEDER_REACH = 1.0;
    private static final double GRASS_REACH = 1.5;
    // a big animal can't always get right up to a solid feeder, so its path may end up to 2 blocks away
    private static final int FEEDER_PATH_ACCURACY = 2;
    // gives up if it can't get there in time (10 seconds)
    private static final int GIVE_UP_TICKS = 200;

    private enum Food { FEEDER, GRASS }

    private final PathfinderMob mob;
    private final AnimalCare care;
    private final double speed;
    @Nullable private BlockPos target;
    private Food food;
    private int travelTicks;
    private int eatTicks;

    public SeekFoodGoal(PathfinderMob mob, AnimalCare care, double speed) {
        this.mob = mob;
        this.care = care;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!care.wantsFood() || !care.canGoForFood()) return false;
        // don't search every tick
        if (mob.getRandom().nextInt(reducedTickDelay(40)) != 0) return false;
        return pickTarget();
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && care.canGoForFood() && (eatTicks > 0 || travelTicks < GIVE_UP_TICKS) && isStillFood(target);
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
        care.seekingFood = false;
        target = null;
        eatTicks = 0;
        care.setEatingAnimation(false);
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (target == null) return;
        mob.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);

        // eating: stand still with the eating flag on, then take the bite
        if (eatTicks > 0) {
            eatTicks--;
            if (eatTicks == 0) {
                eat();
                // grazing: keep going to the next grass until grass can't fill it any more
                if (food == Food.GRASS && care.canGraze() && pickNextGrass()) {
                    travelTicks = 0;
                    moveToTarget();
                } else {
                    target = null; // done; the goal stops and can pick new food later
                }
            }
            return;
        }

        // walking there
        travelTicks++;
        if (isCloseEnough(target)) {
            mob.getNavigation().stop();
            care.setEatingAnimation(true); // the future grazing animation plays while this is on
            eatTicks = ScrapsExtrasCommonConfig.EATING_TIME.get();
        } else if (travelTicks % 20 == 0) {
            moveToTarget();
        }
    }

    // -- choosing food --

    private boolean pickTarget() {
        if (care.staysPut()) {
            // can't walk (ground-tied): only grass it can already reach
            food = Food.GRASS;
            return pickNextGrass();
        }
        BlockPos feeder = ScrapsExtrasCommonConfig.SEEK_FOOD.get() ? care.findNearest(care.feederSearchRadius(), this::isFeederWithFood) : null;
        BlockPos grass = care.canGraze() ? care.findNearest(ScrapsExtrasCommonConfig.GRASS_SEARCH_RADIUS.get(), this::isEdibleGrass) : null;

        if (feeder != null && (grass == null || mob.getRandom().nextInt(100) >= ScrapsExtrasCommonConfig.GRAZE_ANYWAY_CHANCE.get())) {
            target = feeder;
            food = Food.FEEDER;
        } else if (grass != null) {
            target = grass;
            food = Food.GRASS;
        } else {
            target = null;
        }
        return target != null;
    }

    private boolean pickNextGrass() {
        if (!care.canGraze()) {
            target = null;
        } else if (care.staysPut()) {
            target = care.findNearest(1, pos -> isEdibleGrass(pos) && isCloseEnough(pos));
        } else {
            target = care.findNearest(ScrapsExtrasCommonConfig.GRASS_SEARCH_RADIUS.get(), this::isEdibleGrass);
        }
        return target != null;
    }

    private boolean isStillFood(BlockPos pos) {
        return food == Food.FEEDER ? isFeederWithFood(pos) : isEdibleGrass(pos);
    }

    private boolean isFeederWithFood(BlockPos pos) {
        return care.foodIn(mob.level().getBlockState(pos)) > 0;
    }

    // a grass block with room to stand on it
    private boolean isEdibleGrass(BlockPos pos) {
        Level level = mob.level();
        return level.getBlockState(pos).is(SETags.Blocks.EDIBLE_GRASS)
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    // -- moving + eating --

    private void moveToTarget() {
        if (care.staysPut()) return; // only eats what it can already reach
        if (food == Food.FEEDER) {
            // a feeder can be solid, so ask for a path that ends near it
            Path path = mob.getNavigation().createPath(target, FEEDER_PATH_ACCURACY);
            mob.getNavigation().moveTo(path, speed);
        } else {
            // grass: walk onto it
            mob.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 1, target.getZ() + 0.5, speed);
        }
    }

    private boolean isCloseEnough(BlockPos pos) {
        if (food == Food.FEEDER) {
            // its body is within reach of the feeder
            return mob.getBoundingBox().inflate(FEEDER_REACH).intersects(new AABB(pos));
        }
        return mob.position().distanceToSqr(Vec3.atBottomCenterOf(pos.above())) <= GRASS_REACH * GRASS_REACH;
    }

    private void eat() {
        care.setEatingAnimation(false);
        Level level = mob.level();
        if (food == Food.FEEDER) {
            care.eatFrom(level, target);
        } else {
            eatGrass(level);
            care.eatGrass();
        }
    }

    // like a sheep: eat the plant on top if there is one, otherwise the grass block turns to dirt
    // Blocks only change when mobgriefing allowed
    private void eatGrass(Level level) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, mob)) return;
        BlockPos above = target.above();
        BlockState plant = level.getBlockState(above);
        if (plant.is(Blocks.GRASS) || plant.is(Blocks.FERN) || plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.LARGE_FERN)) {
            level.destroyBlock(above, false);
        } else if (level.getBlockState(target).is(Blocks.GRASS_BLOCK)) {
            level.levelEvent(2001, target, Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()));
            level.setBlock(target, Blocks.DIRT.defaultBlockState(), 2);
        }
    }
}

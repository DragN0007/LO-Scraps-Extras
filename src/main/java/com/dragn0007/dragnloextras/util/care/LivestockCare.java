package com.dragn0007.dragnloextras.util.care;

import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.SleepingCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.entity.ai.FleeRainGoal;
import com.dragn0007.dragnloextras.entity.ai.SleepGoal;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;

public final class LivestockCare {

    private LivestockCare() {}

    public static void addGoals(Animal animal, GoalSelector goals) {
        goals.addGoal(0, new SleepGoal(animal));
        goals.addGoal(1, new FleeRainGoal(animal, 1.2F));
        // rabid animals attack
        goals.addGoal(1, new NearestAttackableTargetGoal<>(animal, LivingEntity.class, 10, true, false, entity ->
                (entity instanceof Player || entity instanceof Villager || entity instanceof Animal) && !animal.isBaby() && animal.hasEffect(SEEffects.RABIES.get())));
    }

    // a sleeping animal stops looking at players (and stops any other goals given, like following its herd)
    @SafeVarargs
    public static void tickSleep(Animal animal, GoalSelector goals, Class<? extends Goal>... alsoStop) {
        if (animal.level().isClientSide || !ScrapsExtrasCommonConfig.SLEEPING.get()) return;
        SleepingCapabilityInterface sleepingCap = animal.getCapability(SECapabilities.SLEEPING_CAPABILITY).orElse(null);
        if (sleepingCap != null && sleepingCap.isSleeping()) {
            goals.getAvailableGoals().removeIf(goal -> goal.getGoal() instanceof LookAtPlayerGoal);
            for (Class<? extends Goal> goalClass : alsoStop) {
                goals.getAvailableGoals().removeIf(goal -> goalClass.isInstance(goal.getGoal()));
            }
        }
    }

    // scrapes now and then, and a bite from a rabid animal can pass rabies on (half the time)
    public static void hurt(Animal animal, DamageSource source, float damage) {
        if (!ScrapsExtrasCommonConfig.AILMENT_SYSTEM.get()) return;

        if (animal.getRandom().nextDouble() <= damage / 10) {
            animal.addEffect(new MobEffectInstance(SEEffects.ABRASION.get(), ScrapsExtrasCommonConfig.INFECTION_TICK.get() + 20, 0, false, false));
        }

        if (ScrapsExtrasCommonConfig.RABIES.get() && animal.getRandom().nextDouble() <= 0.50) {
            if (source.getEntity() instanceof Animal attacker && attacker.hasEffect(SEEffects.RABIES.get())) {
                animal.addEffect(new MobEffectInstance(SEEffects.RABIES.get(), MobEffectInstance.INFINITE_DURATION, 0, false, false));
            }
        }
    }
}

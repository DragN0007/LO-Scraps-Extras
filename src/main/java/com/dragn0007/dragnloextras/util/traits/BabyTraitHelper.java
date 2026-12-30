package com.dragn0007.dragnloextras.util.traits;

import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.Random;

public class BabyTraitHelper {
    public static void setTraitEffect(LivingEntity entity) {
        TraitStats.apply(entity);
        entity.setHealth(entity.getMaxHealth());
    }
}
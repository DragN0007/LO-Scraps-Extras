package com.dragn0007.dragnloextras.util.traits;

import net.minecraft.world.entity.LivingEntity;

public class BabyTraitHelper {
    public static void setTraitEffect(LivingEntity entity) {
        TraitStats.apply(entity);
        entity.setHealth(entity.getMaxHealth());
    }
}
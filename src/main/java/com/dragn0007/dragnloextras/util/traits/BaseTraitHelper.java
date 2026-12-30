package com.dragn0007.dragnloextras.util.traits;

import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.effects.SEEffects;
import com.dragn0007.dragnloextras.network.SyncTraitPacket;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.ITraitByBreedTypeHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.Random;

public class BaseTraitHelper {
    // total number of tries before giving up on "good traits only"
    // (to prevent forever looping in the case of a breed list with only bad traits)
    private static final int MAX_ROLLS = 50;

    public static void setBaseTrait(LivingEntity entity, boolean byBreed) {
        if (!ScrapsExtrasCommonConfig.TRAITS_SYSTEM.get()) return;

        entity.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
            boolean breed = byBreed && ScrapsExtrasCommonConfig.TRAITS_BY_BREED.get();
            for (int roll = 0; roll < MAX_ROLLS; roll++) {
                if (breed) {
                    ((ITraitByBreedTypeHolder) entity).setTraitByBreedType();
                } else {
                    cap.setTrait(entity.getRandom().nextInt(Trait.values().length));
                }
                if (!ScrapsExtrasCommonConfig.GOOD_TRAITS_ONLY.get() || !Trait.isBad(cap.getTrait())) break;
            }
            SyncTraitPacket.syncToTracking(entity, cap.getTrait());
            TraitStats.apply(entity, cap.getTrait());
        });
    }
}

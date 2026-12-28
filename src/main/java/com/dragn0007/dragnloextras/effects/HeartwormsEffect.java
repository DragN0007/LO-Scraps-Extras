package com.dragn0007.dragnloextras.effects;

import com.dragn0007.dragnloextras.util.EffectTimers;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class HeartwormsEffect extends MobEffect {
    public HeartwormsEffect(MobEffectCategory pCategory, int pColor) {
        super(pCategory, pColor);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            if (entity.hasEffect(SEEffects.HEARTWORMS.get())) {
                int amp = entity.getEffect(SEEffects.HEARTWORMS.get()).getAmplifier();
                int duration = entity.getEffect(SEEffects.HEARTWORMS.get()).getDuration();

                entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, amp + 1, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, amp, false, false));

                int deathTick = EffectTimers.get(entity, "heartworms");
                if (ScrapsExtrasCommonConfig.INFECTIONS.get() && ScrapsExtrasCommonConfig.LETHAL_HEARTWORMS.get() && deathTick < ScrapsExtrasCommonConfig.HEARTWORMS_DEATH_TICK.get())
                    deathTick = EffectTimers.tick(entity, "heartworms");
                if (deathTick >= ScrapsExtrasCommonConfig.HEARTWORMS_DEATH_TICK.get() && EffectTimers.isDamageTick(entity, amplifier)) {
                    float damage;
                    if (amplifier > 0) {
                        damage = 1F * amplifier;
                    } else {
                        damage = 1F;
                    }
                    entity.hurt(entity.damageSources().generic(), damage);
                }
            }
        }
    }

    //how fast the entity takes damage (how fast applyEffectTick() is run)
    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
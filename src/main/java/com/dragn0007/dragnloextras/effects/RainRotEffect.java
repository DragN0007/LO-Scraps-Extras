package com.dragn0007.dragnloextras.effects;

import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnloextras.util.EffectTimers;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Unique;

import java.util.Random;

public class RainRotEffect extends MobEffect {
    public RainRotEffect(MobEffectCategory pCategory, int pColor) {
        super(pCategory, pColor);
    }

    Random random = new Random();

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            if (entity.hasEffect(SEEffects.RAIN_ROT.get())) {
                int amp = entity.getEffect(SEEffects.RAIN_ROT.get()).getAmplifier();
                int duration = entity.getEffect(SEEffects.RAIN_ROT.get()).getDuration();
                boolean active = entity instanceof OHorse horse && horse.isSaddled() && horse.isVehicle();
                if (entity.tickCount % (active ? 100 : 1200) != 0) return; //how often this runs, per animal
                if (active) {
                    entity.hurt(entity.damageSources().generic(), 1F);
                }

                int turnIntoInfectionTick = EffectTimers.tick(entity, "rain_rot");
                if (turnIntoInfectionTick >= ScrapsExtrasCommonConfig.INFECTION_TICK.get() && ScrapsExtrasCommonConfig.INFECTIONS.get()) {
                    EffectTimers.reset(entity, "rain_rot");
                    if (random.nextDouble() <= 0.0008) {
                        entity.addEffect(new MobEffectInstance(SEEffects.INFECTION.get(), MobEffectInstance.INFINITE_DURATION, 1, true, false));
                    }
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
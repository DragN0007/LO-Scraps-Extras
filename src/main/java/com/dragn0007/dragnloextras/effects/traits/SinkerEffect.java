package com.dragn0007.dragnloextras.effects.traits;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

public class SinkerEffect extends MobEffect {
    public SinkerEffect(MobEffectCategory pCategory, int pColor) {
        super(pCategory, pColor);
    }

    public static final UUID SINKER_MOD_UUID = UUID.fromString("4f8f7920-0e41-42e5-b452-2fe6fa7c6b92");
    public static final AttributeModifier SIMKER_MOD = new AttributeModifier(SINKER_MOD_UUID, "Sinker swim speed mod", -0.4D, AttributeModifier.Operation.MULTIPLY_TOTAL);

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            AttributeInstance swimSpeed = entity.getAttribute(ForgeMod.SWIM_SPEED.get());
            if (swimSpeed != null && !swimSpeed.hasModifier(SIMKER_MOD)) {
                swimSpeed.addTransientModifier(SIMKER_MOD);
            }
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
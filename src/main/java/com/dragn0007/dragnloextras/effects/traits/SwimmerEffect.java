package com.dragn0007.dragnloextras.effects.traits;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

public class SwimmerEffect extends MobEffect {
    public SwimmerEffect(MobEffectCategory pCategory, int pColor) {
        super(pCategory, pColor);
    }

    public static final UUID SWIMMER_MOD_UUID = UUID.fromString("15e5f39c-de52-44a5-a7da-2b5d8b970614");
    public static final AttributeModifier SWIMMER_MOD = new AttributeModifier(SWIMMER_MOD_UUID, "Swimmer swim speed mod", +0.5D, AttributeModifier.Operation.MULTIPLY_TOTAL);

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            AttributeInstance swimSpeed = entity.getAttribute(ForgeMod.SWIM_SPEED.get());
            if (swimSpeed != null && !swimSpeed.hasModifier(SWIMMER_MOD)) {
                swimSpeed.addTransientModifier(SWIMMER_MOD);
            }
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
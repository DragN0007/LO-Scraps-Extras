package com.dragn0007.dragnloextras.util.traits;

import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.capabilities.TraitCapabilityInterface;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

public final class TraitStats {

    // same UUID strings as the old trait effects
    private static final UUID SWIFT = UUID.fromString("5d4b254d-f5ea-4e22-bd63-ead4462fbeed");
    private static final UUID LAGGARD = UUID.fromString("55e4df2b-c969-4c00-84c0-4fa2b9ba012f");
    private static final UUID VAULTER = UUID.fromString("baa3a32c-1091-4d44-8a10-a4794d7bc4c8");
    private static final UUID CLIMBER = UUID.fromString("0cf380e4-1053-436c-b386-4fe0caf7acbc");
    private static final UUID BUSTER = UUID.fromString("76651a68-70b2-4f5a-9b16-8ef2ec85b0f1");
    private static final UUID SWIMMER = UUID.fromString("15e5f39c-de52-44a5-a7da-2b5d8b970614");
    private static final UUID SINKER = UUID.fromString("4f8f7920-0e41-42e5-b452-2fe6fa7c6b92");
    private static final UUID STURDY = UUID.fromString("8f1d2a64-5c3b-4e7a-9d10-2b6c4e8f1a37");
    private static final UUID FRAIL = UUID.fromString("c4e7b915-0a2d-4f63-8b5e-7d19a3c6e204");

    private static final double HEALTH_CHANGE = 4.0D; // sturdy / frail : +/- 2 hearts
    private static final double FRAIL_FLOOR = 4.0D; // frail never lowers health below 4 hearts

    // stat traits : permanent attribute modifiers / behaviour traits : tick in this class
    private TraitStats() {}

    public static int trait(LivingEntity entity) {
        return entity.getCapability(SECapabilities.TRAIT_CAPABILITY).map(TraitCapabilityInterface::getTrait).orElse(Trait.UNASSIGNED);
    }

    public static void apply(LivingEntity entity) {
        apply(entity, trait(entity));
    }

    // set modifiers for this trait & remove the others (for pre 1.3 SE animals)
    public static void apply(LivingEntity entity, int trait) {
        set(entity, Attributes.MOVEMENT_SPEED, SWIFT, "Swift speed mod", trait == 2 ? 0.3D : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(entity, Attributes.MOVEMENT_SPEED, LAGGARD, "Laggard speed mod", trait == 10 ? -0.3D : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(entity, Attributes.JUMP_STRENGTH,  VAULTER, "Vaulter jump mod", trait == 3 ? 0.15D : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(entity, ForgeMod.STEP_HEIGHT_ADDITION.get(), CLIMBER, "Climber step mod", trait == 4 ? 2.0D : 0, AttributeModifier.Operation.ADDITION);
        set(entity, Attributes.ATTACK_DAMAGE, BUSTER, "Buster damage mod", trait == 5 ? 1.0D : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(entity, ForgeMod.SWIM_SPEED.get(), SWIMMER, "Swimmer swim speed mod", trait == 14 ? 0.5D : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(entity, ForgeMod.SWIM_SPEED.get(), SINKER, "Sinker swim speed mod", trait == 15 ? -0.4D : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(entity, Attributes.MAX_HEALTH, STURDY, "Sturdy health mod", trait == 6 ? HEALTH_CHANGE : 0, AttributeModifier.Operation.ADDITION);
        set(entity, Attributes.MAX_HEALTH, FRAIL, "Frail health mod", trait == 11 ? -frailAmount(entity) : 0, AttributeModifier.Operation.ADDITION);

        if (entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
    }

    // up to 4 but never below (health floor)
    public static double frailAmount(LivingEntity entity) {
        AttributeInstance health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return 0;
        return Math.min(HEALTH_CHANGE, Math.max(0, health.getBaseValue() - FRAIL_FLOOR));
    }

    // only touches the modifier when its amount changes, 0 removes it
    private static void set(LivingEntity entity, Attribute attribute, UUID id, String name, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier current = instance.getModifier(id);
        if (current != null && current.getAmount() == amount) return;
        if (current != null) instance.removeModifier(id);
        if (amount != 0) instance.addPermanentModifier(new AttributeModifier(id, name, amount, operation));
    }

    // behaviour traits
    public static void tickBehaviour(LivingEntity entity, int trait) {
        if (entity.level().isClientSide() || !ScrapsExtrasCommonConfig.TRAITS_SYSTEM.get()) return;
        RandomSource random = entity.getRandom();
        boolean hurt = entity.getHealth() < entity.getMaxHealth();

        switch (trait) {
            case 0 -> { // brave : heal 2 hearts every 15 sec while hurt
                if (entity.tickCount % 300 == 0 && hurt && entity.isAlive()) entity.heal(4.0F);}
            case 7 -> { // cowardly : while hurt, 50% chance every 15 sec to throw its rider
                if (entity.tickCount % 300 == 00 && hurt && entity.isVehicle() && random.nextDouble() <= 0.5D) entity.ejectPassengers();}
            case 9 -> { // stubborn : 5% chance every minute to throw its rider
                if (entity.tickCount % 1200 == 0 && entity.isVehicle() && random.nextDouble() <= 0.05D) entity.ejectPassengers();
            }
        }
    }


}


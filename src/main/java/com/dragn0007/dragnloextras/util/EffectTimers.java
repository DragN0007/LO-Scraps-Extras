package com.dragn0007.dragnloextras.util;

import com.dragn0007.dragnloextras.ScrapsExtras;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = ScrapsExtras.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EffectTimers {

    private static final String ROOT = "SEEffectTimers";

    private EffectTimers() {}

    private static CompoundTag timers(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(ROOT)) data.put(ROOT, new CompoundTag());
        return data.getCompound(ROOT);
    }

    // add 1 to timer & return new value
    public static int tick(LivingEntity entity, String key) {
        CompoundTag timers = timers(entity);
        int value = timers.getInt(key) + 1;
        timers.putInt(key, value);
        return value;
    }

    public static int get(LivingEntity entity, String key) {
        return timers(entity).getInt(key);
    }

    public static void reset(LivingEntity entity, String key) {
        timers(entity).remove(key);
    }

    // damage every 2 seconds at level 0, faster at higher levels
    public static boolean isDamageTick(LivingEntity entity, int amplifier) {
        int interval = amplifier > 0 ? Math.max(1, 60 / amplifier) : 40;
        return entity.tickCount % interval == 0;
    }

    private static void clear(LivingEntity entity, MobEffect effect) {
        if (effect == null || entity.level().isClientSide) return;
        ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
        if (id != null && id.getNamespace().equals(ScrapsExtras.MODID)) reset(entity, id.getPath());
    }

    // effect was cured
    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        clear(event.getEntity(), event.getEffect());
    }

    // effect ran out
    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null) clear(event.getEntity(), event.getEffectInstance().getEffect());
    }
}

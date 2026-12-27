package com.dragn0007.dragnloextras.compat.jade;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.ScrapsExtras;
import com.dragn0007.dragnloextras.util.AnimalCare;
import com.dragn0007.dragnloextras.util.MountCare;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.impls.ICareHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public class MountHungerTooltip implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {

    public static final ResourceLocation UID = new ResourceLocation(ScrapsExtras.MODID, "mount_hunger");

    @Override
    public void appendServerData(CompoundTag data, EntityAccessor accessor) {
        if (!accessor.getPlayer().isCreative()) return;
        if (!ScrapsExtrasCommonConfig.FEEDING_SYSTEM.get()) return;
        if (accessor.getEntity() instanceof ICareHolder holder) {
            AnimalCare care = holder.scrapsExtras$getCare();
            if (!care.isTamed()) return;
            data.putInt("Fullness", care.fullness());
            data.putBoolean("Hungry", care.hungry);
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("Fullness") || !accessor.showDetails()) return;
        if (!accessor.getPlayer().isCreative()) return; // creative mode only
        if (data.getBoolean("Hungry")) {
            tooltip.add(Component.literal("Hungry").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Fullness: " + data.getInt("Fullness") + "%"));
        }
    }

    @Override
    public ResourceLocation getUid() {return UID;}
}


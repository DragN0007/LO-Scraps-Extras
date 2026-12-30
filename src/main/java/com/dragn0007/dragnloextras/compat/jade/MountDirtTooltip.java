package com.dragn0007.dragnloextras.compat.jade;

import com.dragn0007.dragnloextras.ScrapsExtras;
import com.dragn0007.dragnloextras.util.ScrapsExtrasClientConfig;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.care.AnimalCare;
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

public class MountDirtTooltip implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {

    public static final ResourceLocation UID = new ResourceLocation(ScrapsExtras.MODID, "mount_dirt");

    @Override
    public void appendServerData(CompoundTag data, EntityAccessor accessor) {
        if (!ScrapsExtrasCommonConfig.SEE_EXTRA_INFO.get() || !ScrapsExtrasClientConfig.SEE_EXTRA_INFO.get()) return;
        if (!ScrapsExtrasCommonConfig.HYGIENE_SYSTEM.get()) return;
        if (accessor.getEntity() instanceof ICareHolder holder) {
            AnimalCare care = holder.scrapsExtras$getCare();
            if (!care.isTamed() && care.showsDirt()) return;
            data.putInt("DirtLevel", care.dirtLevel());
            data.putInt("DirtierIn", care.ticksUntilDirtier());
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("DirtLevel") || !accessor.showDetails()) return;
        if (!accessor.getPlayer().isCreative()) return; // creative mode only
        int level = data.getInt("DirtLevel");
        String time = formatTicks(data.getInt("DirtierIn"));
        if (level == 0) {
            tooltip.add(Component.literal("Clean (Dirty in: " + time + ")"));
        } else {
            tooltip.add(Component.literal("Dirt Level: " + level + " (dirtier in " + time + ")").withStyle(ChatFormatting.GOLD));
        }
    }

    // 20 ticks = 1 second; shows seconds under a minute, otherwise minutes
    private static String formatTicks(int ticks) {
        int seconds = ticks / 20;
        return seconds < 60 ? seconds + "s" : (seconds / 60) + "m";
    }

    @Override
    public ResourceLocation getUid() {return UID;}
}

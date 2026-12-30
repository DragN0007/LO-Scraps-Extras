package com.dragn0007.dragnloextras.compat.jade;

import com.dragn0007.dragnloextras.ScrapsExtras;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.util.ScrapsExtrasCommonConfig;
import com.dragn0007.dragnloextras.util.traits.Trait;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public class TraitTooltip implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {

    public static final ResourceLocation UID = new ResourceLocation(ScrapsExtras.MODID, "trait");

    @Override
    public void appendServerData(CompoundTag data, EntityAccessor accessor) {
        if (!ScrapsExtrasCommonConfig.TRAITS_SYSTEM.get()) return;
        accessor.getEntity().getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> data.putInt("Trait", cap.getTrait()));
    }

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("Trait") || !accessor.showDetails()) return;
        int trait = data.getInt("Trait");
        ChatFormatting colour = (trait < 0 || trait == 13) ? ChatFormatting.GRAY : Trait.isBad(trait) ? ChatFormatting.RED : ChatFormatting.GREEN;
        tooltip.add(Component.literal("Trait: ").append(Component.literal(Trait.displayName(trait)).withStyle(colour)));
    }

    @Override
    public ResourceLocation getUid() {return UID;}
}

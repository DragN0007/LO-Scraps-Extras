package com.dragn0007.dragnloextras.items.custom;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.capabilities.HalterCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.HalterColorCapabilityInterface;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.items.SEItems;
import com.dragn0007.dragnloextras.network.SyncHalterLayerPacket;
import com.google.common.collect.Maps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class HalterItem extends Item {

   private static final Map<DyeColor, HalterItem> ITEM_BY_COLOR = Maps.newEnumMap(DyeColor.class);
   private final DyeColor dyeColor;

   public HalterItem(DyeColor p_41080_, Item.Properties p_41081_) {
      super(p_41081_);
      this.dyeColor = p_41080_;
      ITEM_BY_COLOR.put(p_41080_, this);
   }

   public DyeColor getDyeColor() {
      return this.dyeColor;
   }

   public static HalterItem byColor(DyeColor p_41083_) {
      return ITEM_BY_COLOR.get(p_41083_);
   }

   public static boolean hasHalter(AbstractOMount mount) {
      return mount.getCapability(SECapabilities.HALTER_CAPABILITY).map(HalterCapabilityInterface::hasHalter).orElse(false);
   }

   // takes the halter off and drops it in its color (server side only; returns true if halter came off)
   public static boolean removeFrom(AbstractOMount mount) {
      if (mount.level().isClientSide || !hasHalter(mount)) return false;
      HalterCapabilityInterface halter = mount.getCapability(SECapabilities.HALTER_CAPABILITY).orElse(null);
      HalterColorCapabilityInterface halterColor = mount.getCapability(SECapabilities.HALTER_COLOR_CAPABILITY).orElse(null);
      halter.setHaltered(false);
      SyncHalterLayerPacket.syncToTracking(mount, false);
      DyeColor color = halterColor == null ? DyeColor.BROWN : DyeColor.byId(halterColor.getHalterColor().getId());
      mount.spawnAtLocation(SEItems.HALTERS.get(color).get());
      mount.playSound(SoundEvents.LEASH_KNOT_BREAK, 0.5f, 1f);
      return true;
   }

   @Override
   public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
      pTooltipComponents.add(Component.translatable("tooltip.dragnloextras.halter.tooltip").withStyle(ChatFormatting.GRAY));
   }
}
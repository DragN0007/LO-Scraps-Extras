package com.dragn0007.dragnloextras.items.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class StethoscopeItem extends Item {

    public StethoscopeItem() {super(new Item.Properties().stacksTo(1).durability(120));}

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player pPlayer, LivingEntity entity, InteractionHand pUsedHand) {
        stack.setDamageValue(stack.getDamageValue() + 1);
        if (stack.getDamageValue() > stack.getMaxDamage() - 1) stack.shrink(1);
        return InteractionResult.sidedSuccess(pPlayer.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        pTooltipComponents.add(Component.translatable("Provides health information for certain O-Animals.").withStyle(ChatFormatting.GRAY));
    }
}

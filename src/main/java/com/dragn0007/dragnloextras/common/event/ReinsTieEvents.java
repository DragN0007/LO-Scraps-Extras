package com.dragn0007.dragnloextras.common.event;

import com.dragn0007.dragnloextras.ScrapsExtras;
import com.dragn0007.dragnloextras.entity.reins.ReinsTieEntity;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ScrapsExtras.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ReinsTieEvents {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty())
            return;

        Direction face = event.getFace();
        if (face == null || face == Direction.DOWN) return;

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!level.getBlockState(pos).isFaceSturdy(level, pos, face)) return;

        List<Mob> led = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(10.0),
                mob -> mob.getLeashHolder() == player && mob instanceof IReinsHolder reins && reins.scrapsExtras$isHeldByReins());
        if (led.isEmpty()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;

        ReinsTieEntity tie = ReinsTieEntity.place(level, pos, face, event.getHitVec().getLocation());
        for (Mob mob : led) {
            mob.setLeashedTo(tie, true);
        }
        tie.playSound(SoundEvents.LEASH_KNOT_PLACE, 0.5F, 1.0F);
    }
}

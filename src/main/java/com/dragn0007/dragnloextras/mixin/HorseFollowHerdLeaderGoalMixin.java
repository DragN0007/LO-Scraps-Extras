package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.ai.HorseFollowHerdLeaderGoal;
import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnloextras.util.impls.IMountCareHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HorseFollowHerdLeaderGoal.class)
public abstract class HorseFollowHerdLeaderGoalMixin {

    @Shadow(remap = false) @Final public OHorse mob;

    @Unique
    private boolean scrapsExtras$goingForFood() {
        return (Object) mob instanceof IMountCareHolder holder && holder.scrapsExtras$getCare().seekingFood;
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void scrapsExtras$canUse(CallbackInfoReturnable<Boolean> cir) {
        if (scrapsExtras$goingForFood()) cir.setReturnValue(false);
    }

    @Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
    private void scrapsExtras$canContinueToUse(CallbackInfoReturnable<Boolean> cir) {
        if (scrapsExtras$goingForFood()) cir.setReturnValue(false);
    }
}

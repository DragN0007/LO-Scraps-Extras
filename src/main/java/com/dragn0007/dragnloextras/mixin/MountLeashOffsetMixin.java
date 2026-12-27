package com.dragn0007.dragnloextras.mixin;


import com.dragn0007.dragnlivestock.entities.caribou.Caribou;
import com.dragn0007.dragnlivestock.entities.donkey.ODonkey;
import com.dragn0007.dragnlivestock.entities.horse.OHorse;
import com.dragn0007.dragnlivestock.entities.mule.OMule;
import com.dragn0007.dragnlivestock.entities.unicorn.Unicorn;
import com.dragn0007.dragnloextras.entity.reins.ReinsRenderHelper;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({OHorse.class, OMule.class, ODonkey.class, Unicorn.class, Caribou.class})
public abstract class MountLeashOffsetMixin {
    @Inject(method = "getLeashOffset()Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void scrapsExtras$reinsLeashOffset(CallbackInfoReturnable<Vec3> cir) {
        Object self = this;
        if (self instanceof Entity entity && entity.level().isClientSide
            && self instanceof IReinsHolder reins && reins.scrapsExtras$isHeldByReins()) {
            Vec3 anchor = ReinsRenderHelper.ropeAnchor(entity);
            if (anchor != null) {
                cir.setReturnValue(anchor);
            }
        }
    }
}

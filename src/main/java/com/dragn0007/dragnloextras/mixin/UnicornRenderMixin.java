package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.unicorn.Unicorn;
import com.dragn0007.dragnlivestock.entities.unicorn.UnicornRender;
import com.dragn0007.dragnloextras.entity.reins.ReinsRenderHelper;
import com.dragn0007.dragnloextras.entity.UnicornExtrasLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;

@Mixin(UnicornRender.class)
public abstract class UnicornRenderMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void addCustomLayer(EntityRendererProvider.Context ctx, CallbackInfo ci) {
        UnicornRender self = (UnicornRender) (Object) this;
        self.addRenderLayer(new UnicornExtrasLayer(self));
    }

    @SuppressWarnings("MixinAnnotationTarget")
    @Inject(
            target = @Desc(
                    value = "preRender",
                    args = {
                            PoseStack.class, Unicorn.class, BakedGeoModel.class, MultiBufferSource.class,
                            VertexConsumer.class, boolean.class, float.class, int.class, int.class,
                            float.class, float.class, float.class, float.class
                    }
            ),
            at = @At("RETURN"),
            remap = false
    )
    private void scrapsExtras$hideReins(PoseStack poseStack, Unicorn animatable, BakedGeoModel model,
                                        MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                                        float partialTick, int packedLight, int packedOverlay,
                                        float red, float green, float blue, float alpha, CallbackInfo ci) {
        ReinsRenderHelper.apply(model, animatable, isReRender);
    }
}

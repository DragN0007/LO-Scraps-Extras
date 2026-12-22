package com.dragn0007.dragnloextras.mixin;

import com.dragn0007.dragnlivestock.entities.caribou.Caribou;
import com.dragn0007.dragnlivestock.entities.caribou.CaribouRender;
import com.dragn0007.dragnloextras.entity.CaribouExtrasLayer;
import com.dragn0007.dragnloextras.entity.reins.ReinsRenderHelper;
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

@Mixin(CaribouRender.class)
public abstract class CaribouRenderMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void addCustomLayer(EntityRendererProvider.Context ctx, CallbackInfo ci) {
        CaribouRender self = (CaribouRender) (Object) this;
        self.addRenderLayer(new CaribouExtrasLayer(self));
    }

    @SuppressWarnings("MixinAnnotationTarget")
    @Inject(
            target = @Desc(
                    value = "preRender",
                    args = {
                            PoseStack.class, Caribou.class, BakedGeoModel.class, MultiBufferSource.class,
                            VertexConsumer.class, boolean.class, float.class, int.class, int.class,
                            float.class, float.class, float.class, float.class
                    }
            ),
            at = @At("RETURN"),
            remap = false
    )
    private void scrapsExtras$hideReins(PoseStack poseStack, Caribou animatable, BakedGeoModel model,
                                        MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                                        float partialTick, int packedLight, int packedOverlay,
                                        float red, float green, float blue, float alpha, CallbackInfo ci) {
        ReinsRenderHelper.apply(model, animatable, isReRender);
    }
}

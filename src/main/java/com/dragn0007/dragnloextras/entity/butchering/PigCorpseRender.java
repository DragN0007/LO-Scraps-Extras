package com.dragn0007.dragnloextras.entity.butchering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PigCorpseRender extends GeoEntityRenderer<PigCorpse> {

    public PigCorpseRender(EntityRendererProvider.Context renderManager) {
        super(renderManager, new PigCorpseModel());
    }

    @Override
    public void preRender(PoseStack poseStack, PigCorpse animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (animatable.getButcherStage() == 0) {
            model.getBone("head").ifPresent(b -> b.setHidden(false));
            model.getBone("neck").ifPresent(b -> b.setHidden(false));
            model.getBone("fat").ifPresent(b -> b.setHidden(false));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 1) {
            model.getBone("head").ifPresent(b -> b.setHidden(true));
            model.getBone("neck").ifPresent(b -> b.setHidden(true));
            model.getBone("fat").ifPresent(b -> b.setHidden(true));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 2) {
            model.getBone("head").ifPresent(b -> b.setHidden(true));
            model.getBone("neck").ifPresent(b -> b.setHidden(true));
            model.getBone("fat").ifPresent(b -> b.setHidden(true));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 3) {
            model.getBone("head").ifPresent(b -> b.setHidden(true));
            model.getBone("neck").ifPresent(b -> b.setHidden(true));
            model.getBone("fat").ifPresent(b -> b.setHidden(true));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 4) {
            model.getBone("head").ifPresent(b -> b.setHidden(true));
            model.getBone("neck").ifPresent(b -> b.setHidden(true));
            model.getBone("fat").ifPresent(b -> b.setHidden(true));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 5) {
            model.getBone("head").ifPresent(b -> b.setHidden(true));
            model.getBone("neck").ifPresent(b -> b.setHidden(true));
            model.getBone("fat").ifPresent(b -> b.setHidden(true));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(true));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(true));
        } else {
            model.getBone("head").ifPresent(b -> b.setHidden(false));
            model.getBone("neck").ifPresent(b -> b.setHidden(false));
            model.getBone("fat").ifPresent(b -> b.setHidden(false));
            model.getBone("front_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("front_right_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_left_leg").ifPresent(b -> b.setHidden(false));
            model.getBone("back_right_leg").ifPresent(b -> b.setHidden(false));
        }

        if (animatable.isMeatBreed()) {
            poseStack.scale(1.2F, 1.2F, 1.2F);
        } else {
            poseStack.scale(1.0F, 1.0F, 1.0F);
        }
        super.preRender(poseStack, this.animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

}
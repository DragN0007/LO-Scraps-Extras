package com.dragn0007.dragnloextras.entity.butchering;

import com.dragn0007.dragnlivestock.util.LOUtils;
import com.dragn0007.dragnlivestock.util.LivestockOverhaulClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.Optional;

public class CowCorpseRender extends GeoEntityRenderer<CowCorpse> {

    public CowCorpseRender(EntityRendererProvider.Context renderManager) {
        super(renderManager, new CowCorpseModel());
    }

    @Override
    public void preRender(PoseStack poseStack, CowCorpse animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        Optional<GeoBone> body = this.getGeoModel().getBone("body");
        Optional<GeoBone> head = this.getGeoModel().getBone("head");
        Optional<GeoBone> neck = this.getGeoModel().getBone("neck");
        Optional<GeoBone> body_armor = this.getGeoModel().getBone("body_armor");
        Optional<GeoBone> neck_armor = this.getGeoModel().getBone("neck_armor");
        Optional<GeoBone> wagon_harness = this.getGeoModel().getBone("wagon_harness");
        Optional<GeoBone> tail = this.getGeoModel().getBone("tail");
        Optional<GeoBone> front_left_leg = this.getGeoModel().getBone("front_left_leg");
        Optional<GeoBone> front_right_leg = this.getGeoModel().getBone("front_right_leg");
        Optional<GeoBone> back_left_leg = this.getGeoModel().getBone("back_left_leg");
        Optional<GeoBone> back_right_leg = this.getGeoModel().getBone("back_right_leg");
        Optional<GeoBone> horns_1 = this.getGeoModel().getBone("horns_1");
        Optional<GeoBone> horns_2 = this.getGeoModel().getBone("horns_2");
        Optional<GeoBone> horns_3 = this.getGeoModel().getBone("horns_3");
        Optional<GeoBone> horns_4 = this.getGeoModel().getBone("horns_4");
        Optional<GeoBone> horns_5 = this.getGeoModel().getBone("horns_5");
        Optional<GeoBone> horns_6 = this.getGeoModel().getBone("horns_6");
        Optional<GeoBone> horns_7 = this.getGeoModel().getBone("horns_7");
        Optional<GeoBone> horns_8 = this.getGeoModel().getBone("horns_8");
        Optional<GeoBone> horns_9 = this.getGeoModel().getBone("horns_9");
        Optional<GeoBone> horns_10 = this.getGeoModel().getBone("horns_10");
        Optional<GeoBone> body_fluff = this.getGeoModel().getBone("body_fluff");
        Optional<GeoBone> neck_fluff = this.getGeoModel().getBone("neck_fluff");
        Optional<GeoBone> head_fluff = this.getGeoModel().getBone("head_fluff");
        Optional<GeoBone> fat = this.getGeoModel().getBone("fat");
        Optional<GeoBone> crest = this.getGeoModel().getBone("crest");
        Optional<GeoBone> hump = this.getGeoModel().getBone("hump");
        Optional<GeoBone> udders = this.getGeoModel().getBone("utters");

        //culls unnecessary bones at a certain distance to improve performance
        Player player = Minecraft.getInstance().player;
        double distanceSq = animatable.distanceToSqr(player);
        boolean atCullDistance = distanceSq > LivestockOverhaulClientConfig.CULL_CUBES_DISTANCE.get();
        if (player != null) {
            if (LivestockOverhaulClientConfig.CULL_HIDDEN.get())
                if (body.isPresent()) {body.ifPresent(b -> b.setHidden(LOUtils.entityIsHidden(animatable)));}
            if (wagon_harness.isPresent()) {wagon_harness.ifPresent(b -> b.setHidden(true));}
            if (body_armor.isPresent()) {body_armor.ifPresent(b -> b.setHidden(true));}
            if (neck_armor.isPresent()) {neck_armor.ifPresent(b -> b.setHidden(true));}
            if (horns_1.isPresent()) {horns_1.ifPresent(b -> b.setHidden(true));}
            if (horns_2.isPresent()) {horns_2.ifPresent(b -> b.setHidden(true));}
            if (horns_3.isPresent()) {horns_3.ifPresent(b -> b.setHidden(true));}
            if (horns_4.isPresent()) {horns_4.ifPresent(b -> b.setHidden(true));}
            if (horns_5.isPresent()) {horns_5.ifPresent(b -> b.setHidden(true));}
            if (horns_6.isPresent()) {horns_6.ifPresent(b -> b.setHidden(true));}
            if (horns_7.isPresent()) {horns_7.ifPresent(b -> b.setHidden(true));}
            if (horns_8.isPresent()) {horns_8.ifPresent(b -> b.setHidden(true));}
            if (horns_9.isPresent()) {horns_9.ifPresent(b -> b.setHidden(true));}
            if (horns_10.isPresent()) {horns_10.ifPresent(b -> b.setHidden(true));}
            if (udders.isPresent()) {udders.ifPresent(b -> b.setHidden(true));}
            if (tail.isPresent()) {tail.ifPresent(b -> b.setHidden(atCullDistance));}
            if (crest.isPresent()) {crest.ifPresent(b -> b.setHidden(true));}
            if (hump.isPresent()) {hump.ifPresent(b -> b.setHidden(true));}
            if (tail.isPresent()) {tail.ifPresent(b -> b.setHidden(atCullDistance));}
            if (body_fluff.isPresent()) {body_fluff.ifPresent(b -> b.setHidden(true));}
            if (neck_fluff.isPresent()) {neck_fluff.ifPresent(b -> b.setHidden(true));}
            if (head_fluff.isPresent()) {head_fluff.ifPresent(b -> b.setHidden(true));}
        }
        if (atCullDistance) return;
        
        if (animatable.getButcherStage() == 0) {
            head.ifPresent(b -> b.setHidden(false));
            neck.ifPresent(b -> b.setHidden(false));
            fat.ifPresent(b -> b.setHidden(false));
            front_left_leg.ifPresent(b -> b.setHidden(false));
            front_right_leg.ifPresent(b -> b.setHidden(false));
            back_left_leg.ifPresent(b -> b.setHidden(false));
            back_right_leg.ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 1) {
            head.ifPresent(b -> b.setHidden(true));
            neck.ifPresent(b -> b.setHidden(true));
            fat.ifPresent(b -> b.setHidden(true));
            front_left_leg.ifPresent(b -> b.setHidden(false));
            front_right_leg.ifPresent(b -> b.setHidden(false));
            back_left_leg.ifPresent(b -> b.setHidden(false));
            back_right_leg.ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 2) {
            head.ifPresent(b -> b.setHidden(true));
            neck.ifPresent(b -> b.setHidden(true));
            fat.ifPresent(b -> b.setHidden(true));
            front_left_leg.ifPresent(b -> b.setHidden(true));
            front_right_leg.ifPresent(b -> b.setHidden(false));
            back_left_leg.ifPresent(b -> b.setHidden(false));
            back_right_leg.ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 3) {
            head.ifPresent(b -> b.setHidden(true));
            neck.ifPresent(b -> b.setHidden(true));
            fat.ifPresent(b -> b.setHidden(true));
            front_left_leg.ifPresent(b -> b.setHidden(true));
            front_right_leg.ifPresent(b -> b.setHidden(true));
            back_left_leg.ifPresent(b -> b.setHidden(false));
            back_right_leg.ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 4) {
            head.ifPresent(b -> b.setHidden(true));
            neck.ifPresent(b -> b.setHidden(true));
            fat.ifPresent(b -> b.setHidden(true));
            front_left_leg.ifPresent(b -> b.setHidden(true));
            front_right_leg.ifPresent(b -> b.setHidden(true));
            back_left_leg.ifPresent(b -> b.setHidden(true));
            back_right_leg.ifPresent(b -> b.setHidden(false));
        } else if (animatable.getButcherStage() == 5) {
            head.ifPresent(b -> b.setHidden(true));
            neck.ifPresent(b -> b.setHidden(true));
            fat.ifPresent(b -> b.setHidden(true));
            front_left_leg.ifPresent(b -> b.setHidden(true));
            front_right_leg.ifPresent(b -> b.setHidden(true));
            back_left_leg.ifPresent(b -> b.setHidden(true));
            back_right_leg.ifPresent(b -> b.setHidden(true));
        } else {
            head.ifPresent(b -> b.setHidden(false));
            neck.ifPresent(b -> b.setHidden(false));
            fat.ifPresent(b -> b.setHidden(false));
            front_left_leg.ifPresent(b -> b.setHidden(false));
            front_right_leg.ifPresent(b -> b.setHidden(false));
            back_left_leg.ifPresent(b -> b.setHidden(false));
            back_right_leg.ifPresent(b -> b.setHidden(false));
        }

        if (animatable.isMeatBreed()) {
            poseStack.scale(1.2F, 1.2F, 1.2F);
        } else if (animatable.isMiniBreed()) {
            poseStack.scale(0.6F, 0.6F, 0.6F);
        } else {
            poseStack.scale(1.0F, 1.0F, 1.0F);
        }
        super.preRender(poseStack, this.animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

}
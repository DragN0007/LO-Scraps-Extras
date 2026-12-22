package com.dragn0007.dragnloextras.entity;

import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public class ReinsRenderHelper {
    private ReinsRenderHelper() {}

    public static void apply(BakedGeoModel model, Object animatable) {
        boolean held = animatable instanceof IReinsHolder reins && reins.scrapsExtras$isHeldByReins();
        model.getBone("reins").ifPresent(bone -> bone.setHidden(held));
    }
}

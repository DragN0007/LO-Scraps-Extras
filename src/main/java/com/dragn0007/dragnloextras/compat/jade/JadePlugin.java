package com.dragn0007.dragnloextras.compat.jade;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.blocks.custom.FeedBowlBlock;
import com.dragn0007.dragnloextras.blocks.custom.FeedTroughBlock;
import com.dragn0007.dragnloextras.entity.butchering.Corpse;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class JadePlugin implements IWailaPlugin {

    // server side: sends the numbers the client can't see
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(new MountHungerTooltip(), AbstractOMount.class);
        registration.registerEntityDataProvider(new MountDirtTooltip(), AbstractOMount.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(new CorpseDespawnTooltip(), Corpse.class);
        registration.registerEntityComponent(new MountHungerTooltip(), AbstractOMount.class);
        registration.registerEntityComponent(new MountDirtTooltip(), AbstractOMount.class);
//        registration.registerEntityComponent(new HorsePregnancyTooltip(), OHorse.class);
        registration.registerBlockComponent(new TroughTooltipProvider(), FeedTroughBlock.class);
        registration.registerBlockComponent(new BowlTooltipProvider(), FeedBowlBlock.class);
    }
}

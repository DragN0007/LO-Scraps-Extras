package com.dragn0007.dragnloextras.compat.jade;

import com.dragn0007.dragnloextras.blocks.custom.FeedBowlBlock;
import com.dragn0007.dragnloextras.blocks.custom.FeedTroughBlock;
import com.dragn0007.dragnloextras.entity.butchering.Corpse;
import net.minecraft.world.entity.animal.Animal;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class JadePlugin implements IWailaPlugin {

    // server side: sends the numbers the client can't see. The hunger and dirt lines cover every animal with a care
    // system (mounts and pets); they check for it themselves.
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(new MountHungerTooltip(), Animal.class);
        registration.registerEntityDataProvider(new MountDirtTooltip(), Animal.class);
        registration.registerEntityDataProvider(new TraitTooltip(), Animal.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(new CorpseDespawnTooltip(), Corpse.class);
        registration.registerEntityComponent(new MountHungerTooltip(), Animal.class);
        registration.registerEntityComponent(new MountDirtTooltip(), Animal.class);
        registration.registerEntityComponent(new TraitTooltip(), Animal.class);
//        registration.registerEntityComponent(new HorsePregnancyTooltip(), OHorse.class);
        registration.registerBlockComponent(new TroughTooltipProvider(), FeedTroughBlock.class);
        registration.registerBlockComponent(new BowlTooltipProvider(), FeedBowlBlock.class);

    }
}

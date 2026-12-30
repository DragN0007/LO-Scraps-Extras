package com.dragn0007.dragnloextras.util.traits;

import com.dragn0007.dragnloextras.ScrapsExtras;
import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import com.dragn0007.dragnloextras.network.SyncTraitPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;

// for converting pre-1.3 animal traits to current system
public final class TraitConversion {

    private TraitConversion() {}

    public static final int VERSION = 1;

    private static final String[] OLD_EFFECTS = {"brave", "immunocompetent", "swift", "vaulter", "climber", "buster", "sturdy",
            "cowardly", "immunosuppressed", "stubborn", "laggard", "frail", "mean", "", "swimmer", "sinker"};

    public static int oldTrait(CompoundTag tag) {
        ListTag effects = tag.getList("ActiveEffects", Tag.TAG_COMPOUND);
        for (int i = 0; i < effects.size(); i++) {
            String id = effects.getCompound(i).getString("forge:id");
            if (!id.startsWith(ScrapsExtras.MODID + ":")) continue;
            String name = id.substring(ScrapsExtras.MODID.length() + 1);
            for (int trait = 0; trait < OLD_EFFECTS.length; trait++) {
                if (!OLD_EFFECTS[trait].isEmpty() && OLD_EFFECTS[trait].equals(name)) return trait;
            }
        }
        return Trait.UNASSIGNED;
    }

    // run once per animal load on server
    // converts old saves, rolls a trait for animals that never had one, refreshes modifiers
    public static void check(LivingEntity animal, int oldTrait, boolean byBreed) {
        animal.getCapability(SECapabilities.TRAIT_CAPABILITY).ifPresent(cap -> {
            if (cap.getVersion() < TraitConversion.VERSION) {
                // old 0 without brave effect means the animal never got a trait
                int trait = oldTrait != Trait.UNASSIGNED ? oldTrait : (cap.getTrait() == 0 ? Trait.UNASSIGNED : cap.getTrait());
                cap.setTrait(trait);
                cap.setVersion(TraitConversion.VERSION);
                SyncTraitPacket.syncToTracking(animal, trait);
            }

            if (cap.getTrait() == Trait.UNASSIGNED) {
                BaseTraitHelper.setBaseTrait(animal, byBreed);
            } else {
                TraitStats.apply(animal, cap.getTrait());
            }
        });
    }
}

package com.dragn0007.dragnloextras.capabilities;

import com.dragn0007.dragnloextras.util.traits.Trait;
import com.dragn0007.dragnloextras.util.traits.TraitConversion;
import net.minecraft.nbt.CompoundTag;

public class TraitCapabilityImplementation implements TraitCapabilityInterface {

    private static final String NBT_KEY_TRAIT = "trait";

    private static final String NBT_KEY_VERSION = "trait_version";

    private int trait = Trait.UNASSIGNED;
    private int version = TraitConversion.VERSION;

    @Override
    public int getTrait() {
        return this.trait;
    }

    @Override
    public void setTrait(int trait) {
        this.trait = trait;
    }

    @Override
    public int getVersion() {
        return this.version;
    }

    @Override
    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public CompoundTag serializeNBT() {
        final CompoundTag tag = new CompoundTag();
        tag.putInt(NBT_KEY_TRAIT, this.getTrait());
        tag.putInt(NBT_KEY_VERSION, this.version);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.setTrait(nbt.getInt(NBT_KEY_TRAIT));
        this.version = nbt.getInt(NBT_KEY_VERSION);
    }
}
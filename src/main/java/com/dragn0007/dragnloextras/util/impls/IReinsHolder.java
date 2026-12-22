package com.dragn0007.dragnloextras.util.impls;

import net.minecraft.world.entity.player.Player;

public interface IReinsHolder {
    boolean scrapsExtras$isHeldByReins();
    void scrapsExtras$setHeldByReins(boolean held);
    boolean scrapsExtras$canTakeReins(Player player);
    void scrapsExtras$toggleReins(Player player);
}

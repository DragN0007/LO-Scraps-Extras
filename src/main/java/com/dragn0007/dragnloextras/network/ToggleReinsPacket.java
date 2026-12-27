package com.dragn0007.dragnloextras.network;

import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ToggleReinsPacket {
    private final int entityId;

    public ToggleReinsPacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(ToggleReinsPacket msg, FriendlyByteBuf buffer) {
        buffer.writeInt(msg.entityId);
    }

    public static ToggleReinsPacket decode(FriendlyByteBuf buffer) {
        return new ToggleReinsPacket(buffer.readInt());
    }

    public static void handle(ToggleReinsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            Entity entity = player.level().getEntity(msg.entityId);
            if (!(entity instanceof IReinsHolder reins)) return;

            double maxDist = player.getEntityReach() + 3.0;
            if (player.distanceToSqr(entity) >  maxDist * maxDist) return;

            reins.scrapsExtras$toggleReins(player);
        });
        ctx.get().setPacketHandled(true);
    }
}

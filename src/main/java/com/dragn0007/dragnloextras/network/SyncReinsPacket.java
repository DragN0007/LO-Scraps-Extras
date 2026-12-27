package com.dragn0007.dragnloextras.network;

import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncReinsPacket {
    private final int entityId;
    private final boolean held;

    public SyncReinsPacket(int entityId, boolean held) {
        this.entityId = entityId;
        this.held = held;
    }

    public static void encode(SyncReinsPacket msg, FriendlyByteBuf buffer) {
        buffer.writeInt(msg.entityId);
        buffer.writeBoolean(msg.held);
    }

    public static SyncReinsPacket decode(FriendlyByteBuf buffer) {
        return new SyncReinsPacket(buffer.readInt(), buffer.readBoolean());
    }

    public static void handle(SyncReinsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
            if (level != null && level.getEntity(msg.entityId) instanceof IReinsHolder reins) {
                reins.scrapsExtras$setHeldByReins(msg.held);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static void syncToTracking(Entity entity, boolean held) {
        if (!entity.level().isClientSide) {
            SENetwork.sendToTracking(new SyncReinsPacket(entity.getId(), held), entity);
        }
    }
}

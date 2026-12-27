package com.dragn0007.dragnloextras.network;

import com.dragn0007.dragnloextras.capabilities.SECapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncDirtyLayerPacket {
    private final int entityId;
    private final boolean isDirty;

    public SyncDirtyLayerPacket(int entityId, boolean isDirty) {
        this.entityId = entityId;
        this.isDirty = isDirty;
    }

    public static void encode(SyncDirtyLayerPacket msg, FriendlyByteBuf buffer) {
        buffer.writeInt(msg.entityId);
        buffer.writeBoolean(msg.isDirty);
    }

    public static SyncDirtyLayerPacket decode(FriendlyByteBuf buffer) {
        return new SyncDirtyLayerPacket(buffer.readInt(), buffer.readBoolean());
    }

    public static void handle(SyncDirtyLayerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
            if (level != null) {
                net.minecraft.world.entity.Entity entity = level.getEntity(msg.entityId);
                if (entity != null) {
                    entity.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
                        cap.setDirty(msg.isDirty);
                    });
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static void syncToTracking(Entity entity, boolean value) {
        if (!entity.level().isClientSide) {
            SENetwork.sendToTracking(new SyncDirtyLayerPacket(entity.getId(), value), entity);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        target.getCapability(SECapabilities.DIRTY_CAPABILITY).ifPresent(cap -> {
            SENetwork.sendToPlayer(new SyncDirtyLayerPacket(target.getId(), cap.isDirty()), (ServerPlayer) event.getEntity());
        });
    }
}
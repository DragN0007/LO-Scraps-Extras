package com.dragn0007.dragnloextras.network;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.items.custom.HalterItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RemoveHalterPacket {
    private final int entityId;

    public RemoveHalterPacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(RemoveHalterPacket msg, FriendlyByteBuf buffer) {
        buffer.writeInt(msg.entityId);
    }

    public static RemoveHalterPacket decode(FriendlyByteBuf buffer) {
        return new RemoveHalterPacket(buffer.readInt());
    }

    public static void handle(RemoveHalterPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            Entity entity = player.level().getEntity(msg.entityId);
            if (!(entity instanceof AbstractOMount mount)) return;

            double maxDist = player.getEntityReach() + 3.0;
            if (player.distanceToSqr(mount) > maxDist * maxDist) return;
            if (!player.getMainHandItem().isEmpty()) return;
            if (mount.isVehicle()) return;
            if (!player.getUUID().equals(mount.getOwnerUUID())) {
                player.displayClientMessage(Component.literal("This isn't your mount."), true);
                return;
            }

            HalterItem.removeFrom(mount);
        });
        ctx.get().setPacketHandled(true);
    }
}
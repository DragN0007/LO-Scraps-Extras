package com.dragn0007.dragnloextras.client;

import com.dragn0007.dragnlivestock.entities.util.AbstractOMount;
import com.dragn0007.dragnloextras.ScrapsExtras;
import com.dragn0007.dragnloextras.items.custom.HalterItem;
import com.dragn0007.dragnloextras.network.RemoveHalterPacket;
import com.dragn0007.dragnloextras.network.SENetwork;
import com.dragn0007.dragnloextras.network.ToggleReinsPacket;
import com.dragn0007.dragnloextras.util.impls.IReinsHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Predicate;


@Mod.EventBusSubscriber(modid = ScrapsExtras.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ReinsClientHandler {

    private static final boolean DEBUG_SHOW_ZONES = false;
    private static final boolean DEBUG_HALTER = true;

    private static int lastToggleTick = -100;
    private static int lastHalterTick = -100;

    @SubscribeEvent
    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (Screen.hasControlDown()) return; // ctrl + right-click is for the halter (onHalterKey)

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        AbstractOMount best = findHead(mc, player, (AbstractOMount mount) -> mount instanceof IReinsHolder reins && reins.scrapsExtras$canTakeReins(player));
        if (best == null) return;

        event.setCanceled(true);
        event.setSwingHand(true);

        if (player.tickCount - lastToggleTick < 10) return;
        lastToggleTick = player.tickCount;
        SENetwork.INSTANCE.sendToServer(new ToggleReinsPacket(best.getId()));
    }

    // ctrl + right-click the head with an empty hand: take the halter off (owner only)
    @SubscribeEvent
    public static void onHalterKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (!Screen.hasControlDown() || !player.getMainHandItem().isEmpty()) return;

        AbstractOMount best = findHead(mc, player, (AbstractOMount mount) -> HalterItem.hasHalter(mount) && !mount.isVehicle());
        if (best == null) return;

        // don't hit the mount
        event.setCanceled(true);
        event.setSwingHand(true);

        if (player.tickCount - lastHalterTick < 10) return;
        lastHalterTick = player.tickCount;
        SENetwork.INSTANCE.sendToServer(new RemoveHalterPacket(best.getId()));
    }

    // the nearest mount whose head (see headZones) the player is looking at, for which allowed is true.
    // Null if there's none, or if a block or another entity is in the way.
    @Nullable
    private static AbstractOMount findHead(Minecraft mc, LocalPlayer player, Predicate<AbstractOMount> allowed) {
        float partial = mc.getFrameTime();
        Vec3 eye = player.getEyePosition(partial);
        Vec3 look = player.getViewVector(partial);
        double reach = player.getEntityReach();
        Vec3 end = eye.add(look.scale(reach));

        AbstractOMount best = null;
        double bestDist = Double.MAX_VALUE;
        for (AbstractOMount mount : mc.level.getEntitiesOfClass(AbstractOMount.class, player.getBoundingBox().inflate(reach + 3))) {
            if (!allowed.test(mount)) continue;
            for (AABB zone : headZones(mount, partial)) {
                Optional<Vec3> hit = zone.clip(eye, end);
                if (hit.isPresent()) {
                    double dist = eye.distanceToSqr(hit.get());
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = mount;
                    }
                }
            }
        }
        if (best == null) return null;

        HitResult normalHit = mc.hitResult;
        if (normalHit != null && normalHit.getType() != HitResult.Type.MISS
                && !(normalHit instanceof EntityHitResult entityHit && entityHit.getEntity() == best)
                && eye.distanceToSqr(normalHit.getLocation()) < bestDist) {
            return null;
        }
        return best;
    }

    private static AABB[] headZones(AbstractOMount mount, float partial) {
        float yaw = Mth.rotLerp(partial, mount.yBodyRotO, mount.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 base = mount.getPosition(partial);
        double w = mount.getBbWidth();
        double h = mount.getBbHeight();

        Vec3 neck = base.add(forward.scale(w * 0.55)).add(0, h * 0.75, 0);
        Vec3 head = base.add(forward.scale(w * 0.85)).add(0, h * 0.85, 0);

        return new AABB[] {
                AABB.ofSize(neck, 0.7, 0.8, 0.7),
                AABB.ofSize(head, 0.7, 0.7, 0.7)
        };
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!DEBUG_SHOW_ZONES || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        for (AbstractOMount mount : mc.level.getEntitiesOfClass(AbstractOMount.class, mc.player.getBoundingBox().inflate(8))) {
            for (AABB zone : headZones(mount, partial)) {
                // boxes are drawn relative to the camera
                LevelRenderer.renderLineBox(poseStack, lines, zone.move(-cam.x, -cam.y, -cam.z), 1.0F, 0.0F, 0.0F, 1.0F);
            }
        }
        buffers.endBatch(RenderType.lines());
    }
}
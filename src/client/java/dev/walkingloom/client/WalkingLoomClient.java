package dev.walkingloom.client;

import dev.walkingloom.JournalPayload;
import dev.walkingloom.PlaquePayload;
import dev.walkingloom.RouteViewerPayload;
import dev.walkingloom.WalkingLoom;
import dev.walkingloom.WorkshopPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.chat.Component;

public final class WalkingLoomClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RouteWorldPreview preview = new RouteWorldPreview();
        BlockEntityRenderers.register(WalkingLoom.BANNER_ENTITY, RouteBannerRenderer::new);
        BlockEntityRenderers.register(WalkingLoom.PLAQUE_ENTITY, WorkshopPlaqueRenderer::new);
        WorldRenderEvents.END_EXTRACTION.register(preview::extract);
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(RouteWorldPreview::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> preview.clear());
        ClientPlayNetworking.registerGlobalReceiver(RouteViewerPayload.TYPE, (payload, context) -> {
            preview.clear();
            var client = context.client();
            var world = client.level;
            client.setScreen(new RouteViewerScreen(payload, () -> {
                if (world != null && client.level == world) {
                    preview.show(world, payload);
                }
            }));
        });
        ClientPlayNetworking.registerGlobalReceiver(WorkshopPayload.TYPE, (payload, context) -> {
            var client = context.client();
            if (payload.typeId() == WorkshopPayload.SEAL) {
                client.gui.setOverlayMessage(Component.translatable(
                        "workshop.walkingloom.chapter." + payload.value() + ".seal"), false);
            } else {
                client.setScreen(new WorkshopScreen(payload));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(JournalPayload.TYPE,
                (payload, context) -> context.client().setScreen(new WorkshopScreen(payload, context.client().player)));
        ClientPlayNetworking.registerGlobalReceiver(PlaquePayload.TYPE, (payload, context) -> {
            if (!payload.lines().isEmpty()) {
                context.client().setScreen(new WorkshopPlaqueScreen(payload));
            }
        });
    }
}

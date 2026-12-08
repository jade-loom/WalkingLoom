package dev.walkingloom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.walkingloom.WorkshopPlaqueEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class WorkshopPlaqueRenderer implements BlockEntityRenderer<WorkshopPlaqueEntity, WorkshopPlaqueRenderer.State> {
    private final Font font;

    WorkshopPlaqueRenderer(BlockEntityRendererProvider.Context context) {
        font = context.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WorkshopPlaqueEntity plaque, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(plaque, state, partialTick, camera, breaking);
        state.angle = -plaque.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        state.lines = plaque.lines();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector queue, CameraRenderState camera) {
        if (state.lines.isEmpty()) {
            return;
        }
        poses.pushPose();
        poses.translate(0.5, 0.70, 0.5);
        poses.mulPose(Axis.YP.rotationDegrees(state.angle));
        poses.translate(0, 0, 0.105);
        poses.scale(0.008F, -0.008F, 0.008F);
        int y = -(state.lines.size() * 10) / 2;
        for (int i = 0; i < state.lines.size(); i++) {
            String line = font.plainSubstrByWidth(state.lines.get(i), 102);
            int color = i == 0 ? 0xffffdc9d : 0xfffff1d6;
            queue.submitText(poses, -font.width(line) / 2F, y, Component.literal(line).getVisualOrderText(),
                    false, Font.DisplayMode.NORMAL, LightTexture.FULL_BRIGHT, color, 0, 0);
            y += 10;
        }
        poses.popPose();
    }

    static final class State extends BlockEntityRenderState {
        private List<String> lines = List.of();
        private float angle;
    }
}

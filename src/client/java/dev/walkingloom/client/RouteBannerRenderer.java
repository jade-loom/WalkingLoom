package dev.walkingloom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.walkingloom.Route;
import dev.walkingloom.RouteBannerBlock;
import dev.walkingloom.RouteBannerEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.banner.BannerFlagModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BannerRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class RouteBannerRenderer implements BlockEntityRenderer<RouteBannerEntity, RouteBannerRenderer.State> {
    private static final RenderType THREAD = RenderTypes.entityCutoutNoCull(
            Identifier.withDefaultNamespace("textures/block/white_concrete.png"));
    private final BannerRenderer vanillaBanner;
    private final BannerFlagModel flag;

    RouteBannerRenderer(BlockEntityRendererProvider.Context context) {
        vanillaBanner = new BannerRenderer(context);
        flag = new BannerFlagModel(context.bakeLayer(ModelLayers.STANDING_BANNER_FLAG));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RouteBannerEntity banner, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(banner, state, partialTick, camera, breaking);
        state.baseColor = banner.color();
        state.patterns = BannerPatternLayers.EMPTY;
        state.standing = true;
        state.angle = -banner.getBlockState().getValue(RouteBannerBlock.FACING).toYRot();
        long time = banner.getLevel() == null ? 0 : banner.getLevel().getGameTime();
        long phase = state.blockPos.getX() * 7L + state.blockPos.getY() * 9L + state.blockPos.getZ() * 13L + time;
        state.phase = (Math.floorMod(phase, 100L) + partialTick) / 100.0F;
        state.route = banner.route();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector queue, CameraRenderState camera) {
        vanillaBanner.submit(state, poses, queue, camera);
        Route route = state.route;
        if (route == null) {
            return;
        }
        poses.pushPose();
        poses.translate(0.5F, 0.0F, 0.5F);
        poses.mulPose(Axis.YP.rotationDegrees(state.angle));
        poses.scale(2.0F / 3.0F, -2.0F / 3.0F, -2.0F / 3.0F);
        flag.setupAnim(state.phase);
        flag.root().getChild("flag").translateAndRotate(poses);
        int light = state.lightCoords;
        queue.order(1).submitCustomGeometry(poses, THREAD, (pose, vertices) -> {
            new Stitches(pose, vertices, light, -1).draw(route);
            new Stitches(pose, vertices, light, 1).draw(route);
        });
        poses.popPose();
    }

    static final class State extends BannerRenderState {
        private @Nullable Route route;
    }

    // Coordinates are measured in pixels of the vanilla flag model, with Y pointing down the cloth.
    private record Stitches(PoseStack.Pose pose, VertexConsumer vertices, int light, int side) {
        private static final int OUTLINE = 0xff191625;
        private static final int IVORY = 0xffffe0aa;
        private static final int CLIMB = 0xff91fd80;
        private static final int DESCENT = 0xffff8887;
        private static final int START = 0xff74e9ff;
        private static final int END = 0xffffca59;

        void draw(Route route) {
            int minX = 0, maxX = 0, minZ = 0, maxZ = 0;
            for (Route.Cell cell : route.positions()) {
                minX = Math.min(minX, cell.x());
                maxX = Math.max(maxX, cell.x());
                minZ = Math.min(minZ, cell.z());
                maxZ = Math.max(maxZ, cell.z());
            }
            float step = Math.min(5.2F, Math.min(16.0F / Math.max(1, maxX - minX), 26.0F / Math.max(1, maxZ - minZ)));
            float originX = -(minX + maxX) * step / 2.0F;
            float originY = 22.0F - (minZ + maxZ) * step / 2.0F;
            line(0, 3.8F, 0, 7.3F, 0.48F, OUTLINE, 0);
            triangle(0, 2.4F, 1.65F, 5.2F, -1.65F, 5.2F, OUTLINE, 0);
            line(0, 3.8F, 0, 7.15F, 0.24F, IVORY, 1);
            triangle(0, 2.9F, 1.18F, 4.93F, -1.18F, 4.93F, IVORY, 1);

            Route.Cell previous = Route.Cell.ORIGIN;
            for (Route.Cell next : route.positions()) {
                line(originX + previous.x() * step, originY + previous.z() * step,
                        originX + next.x() * step, originY + next.z() * step, 0.19F * step, OUTLINE, 0);
                previous = next;
            }
            previous = Route.Cell.ORIGIN;
            for (Route.Cell next : route.positions()) {
                float x = originX + previous.x() * step;
                float y = originY + previous.z() * step;
                float dx = (next.x() - previous.x()) * step;
                float dy = (next.z() - previous.z()) * step;
                int height = next.y() - previous.y();
                if (height == 0) {
                    for (int stitch = 0; stitch < 3; stitch++) {
                        float from = 0.05F + stitch * 0.33F;
                        float to = from + 0.24F;
                        line(x + dx * from, y + dy * from, x + dx * to, y + dy * to, 0.085F * step, IVORY, 1);
                    }
                } else {
                    int color = height > 0 ? CLIMB : DESCENT;
                    line(x, y, x + dx, y + dy, 0.085F * step, color, 1);
                    float middleX = x + dx / 2.0F;
                    float middleY = y + dy / 2.0F;
                    float tip = 0.38F * step * -height;
                    float base = -tip * 0.62F;
                    triangle(middleX, middleY + tip, middleX + 0.29F * step, middleY + base,
                            middleX - 0.29F * step, middleY + base, OUTLINE, 2);
                    triangle(middleX, middleY + tip * 0.82F, middleX + 0.21F * step, middleY + base * 0.73F,
                            middleX - 0.21F * step, middleY + base * 0.73F, color, 3);
                }
                previous = next;
            }
            diamond(originX, originY, step * 0.49F, OUTLINE, 4);
            diamond(originX, originY, step * 0.39F, START, 5);
            diamond(originX, originY, step * 0.25F, OUTLINE, 6);
            float endX = originX + previous.x() * step;
            float endY = originY + previous.z() * step;
            square(endX, endY, step * 0.25F, OUTLINE, 4);
            square(endX, endY, step * 0.16F, END, 7);
        }

        private void line(float x, float y, float toX, float toY, float radius, int color, int layer) {
            float length = (float) Math.hypot(toX - x, toY - y);
            float ox = (toY - y) / length * radius;
            float oy = (x - toX) / length * radius;
            quad(x + ox, y + oy, x - ox, y - oy, toX - ox, toY - oy, toX + ox, toY + oy, color, layer);
        }

        private void triangle(float ax, float ay, float bx, float by, float cx, float cy, int color, int layer) {
            quad(ax, ay, bx, by, cx, cy, cx, cy, color, layer);
        }

        private void square(float x, float y, float r, int color, int layer) {
            quad(x - r, y - r, x + r, y - r, x + r, y + r, x - r, y + r, color, layer);
        }

        private void diamond(float x, float y, float r, int color, int layer) {
            quad(x, y - r, x + r, y, x, y + r, x - r, y, color, layer);
        }

        private void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int color, int layer) {
            vertex(ax, ay, color, layer);
            vertex(bx, by, color, layer);
            vertex(cx, cy, color, layer);
            vertex(dx, dy, color, layer);
        }

        private void vertex(float x, float y, int color, int layer) {
            float z = (side < 0 ? -2.025F : -0.975F) + side * layer * 0.016F;
            vertices.addVertex(pose, -side * x / 16.0F, y / 16.0F, z / 16.0F).setColor(color)
                    .setUv(0.46875F, 0.46875F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, 0, 0, side);
        }
    }
}

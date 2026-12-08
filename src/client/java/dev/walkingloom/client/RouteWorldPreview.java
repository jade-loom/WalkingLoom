package dev.walkingloom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.walkingloom.Route;
import dev.walkingloom.RouteBannerEntity;
import dev.walkingloom.RouteViewerPayload;
import dev.walkingloom.WalkingLoom;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RouteWorldPreview {
    private static final int FADE_TICKS = 10;
    private static final RenderStateDataKey<Frame> FRAME = RenderStateDataKey.create(() -> "walkingloom:route_preview");
    private @Nullable ActivePreview active;

    void show(ClientLevel world, RouteViewerPayload payload) {
        var anchor = payload.lock().orElse(null);
        if (anchor == null || world.getGameTime() >= anchor.previewUntil()) {
            return;
        }
        BlockPos start = anchor.start();
        List<Route.Cell> path = payload.orientedPath();
        Map<BlockPos, Tile> tiles = new LinkedHashMap<>();
        for (int i = 0; i < path.size(); i++) {
            Route.Cell here = path.get(i);
            Route.Cell next = i + 1 < path.size() ? path.get(i + 1) : here;
            int height = i == 0 ? 0 : here.y() - path.get(i - 1).y();
            int color = i == 0 ? RouteViewerScreen.START : RouteViewerScreen.stepColor(height);
            BlockPos feet = start.offset(here.x(), here.y(), here.z());
            tiles.putIfAbsent(feet, new Tile(feet, color, next.x() - here.x(), next.z() - here.z()));
        }
        active = new ActivePreview(world, anchor, payload.route(), List.copyOf(tiles.values()));
    }

    void clear() {
        active = null;
    }

    void extract(WorldExtractionContext context) {
        context.worldState().setData(FRAME, null);
        ActivePreview preview = active;
        if (preview == null) {
            return;
        }
        ClientLevel world = context.world();
        long remaining = preview.anchor.previewUntil() - world.getGameTime();
        if (world != preview.world || remaining <= 0 || !stillAttached(world, preview)) {
            clear();
            return;
        }
        context.worldState().setData(FRAME, new Frame(preview.tiles, Math.min(1.0F, (float) remaining / FADE_TICKS)));
    }

    private static boolean stillAttached(ClientLevel world, ActivePreview preview) {
        BlockPos pos = preview.anchor.pos();
        var lock = world.getBlockState(pos);
        return WalkingLoom.isRouteLock(lock)
                && lock.getValue(BlockStateProperties.HORIZONTAL_FACING) == preview.anchor.facing()
                && world.getBlockEntity(pos.above()) instanceof RouteBannerEntity banner
                && preview.route.equals(banner.route());
    }

    static void render(WorldRenderContext context) {
        Frame frame = context.worldState().getData(FRAME);
        if (frame == null) {
            return;
        }
        VertexConsumer vertices = context.consumers().getBuffer(RenderTypes.debugQuads());
        PoseStack.Pose pose = context.matrices().last();
        Vec3 camera = context.worldState().cameraRenderState.pos;
        for (Tile tile : frame.tiles) {
            drawTile(vertices, pose, camera, tile, frame.alpha);
        }
    }

    private static void drawTile(VertexConsumer vertices, PoseStack.Pose pose, Vec3 camera, Tile tile, float alpha) {
        float x = (float) (tile.feet.getX() - camera.x);
        float y = (float) (tile.feet.getY() - camera.y) + 0.026F;
        float z = (float) (tile.feet.getZ() - camera.z);
        float left = x + 0.065F;
        float right = x + 0.935F;
        float top = z + 0.065F;
        float bottom = z + 0.935F;
        float edge = 0.045F;
        int border = withAlpha(tile.color, 210, alpha);
        quad(vertices, pose, left, top, right, bottom, y, withAlpha(tile.color, 63, alpha));
        quad(vertices, pose, left, top, right, top + edge, y, border);
        quad(vertices, pose, left, bottom - edge, right, bottom, y, border);
        quad(vertices, pose, left, top + edge, left + edge, bottom - edge, y, border);
        quad(vertices, pose, right - edge, top + edge, right, bottom - edge, y, border);

        float cx = x + 0.5F;
        float cz = z + 0.5F;
        int ink = withAlpha(0xfffff0cc, 232, alpha);
        if (tile.dx == 0 && tile.dz == 0) {
            vertices.addVertex(pose, cx, y, cz - 0.18F).setColor(ink);
            vertices.addVertex(pose, cx + 0.18F, y, cz).setColor(ink);
            vertices.addVertex(pose, cx, y, cz + 0.18F).setColor(ink);
            vertices.addVertex(pose, cx - 0.18F, y, cz).setColor(ink);
        } else {
            drawArrow(vertices, pose, cx, y, cz, tile.dx, tile.dz, ink);
        }
    }

    private static void drawArrow(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z,
                                  int dx, int dz, int color) {
        float tipX = x + dx * 0.26F;
        float tipZ = z + dz * 0.26F;
        float baseX = x - dx * 0.04F;
        float baseZ = z - dz * 0.04F;
        float wingX = dz * 0.18F;
        float wingZ = dx * 0.18F;
        vertices.addVertex(pose, tipX, y, tipZ).setColor(color);
        vertices.addVertex(pose, baseX + wingX, y, baseZ - wingZ).setColor(color);
        vertices.addVertex(pose, baseX - wingX, y, baseZ + wingZ).setColor(color);
        vertices.addVertex(pose, baseX - wingX, y, baseZ + wingZ).setColor(color);
        float tailX = x - dx * 0.23F;
        float tailZ = z - dz * 0.23F;
        quad(vertices, pose, Math.min(baseX, tailX) - Math.abs(dz) * 0.065F,
                Math.min(baseZ, tailZ) - Math.abs(dx) * 0.065F,
                Math.max(baseX, tailX) + Math.abs(dz) * 0.065F,
                Math.max(baseZ, tailZ) + Math.abs(dx) * 0.065F, y, color);
    }

    private static void quad(VertexConsumer vertices, PoseStack.Pose pose, float x0, float z0,
                             float x1, float z1, float y, int color) {
        vertices.addVertex(pose, x0, y, z0).setColor(color);
        vertices.addVertex(pose, x1, y, z0).setColor(color);
        vertices.addVertex(pose, x1, y, z1).setColor(color);
        vertices.addVertex(pose, x0, y, z1).setColor(color);
    }

    private static int withAlpha(int color, int opacity, float alpha) {
        return color & 0x00ffffff | Math.round(opacity * alpha) << 24;
    }

    private record ActivePreview(ClientLevel world, RouteViewerPayload.LockAnchor anchor, Route route, List<Tile> tiles) {}

    private record Tile(BlockPos feet, int color, int dx, int dz) {}

    private record Frame(List<Tile> tiles, float alpha) {}
}

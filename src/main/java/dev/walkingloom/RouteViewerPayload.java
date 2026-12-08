package dev.walkingloom;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record RouteViewerPayload(Route route, Optional<LockAnchor> lock) implements CustomPacketPayload {
    public static final int PREVIEW_TICKS = 100;
    public static final Type<RouteViewerPayload> TYPE = new Type<>(WalkingLoom.id("route_viewer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RouteViewerPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(Route.CODEC), RouteViewerPayload::route,
            ByteBufCodecs.optional(LockAnchor.CODEC), RouteViewerPayload::lock,
            RouteViewerPayload::new);

    public List<Route.Cell> orientedPath() {
        int turns = lock.map(LockAnchor::turns).orElse(0);
        List<Route.Cell> path = new ArrayList<>(route.size() + 1);
        path.add(Route.Cell.ORIGIN);
        for (Route.Cell cell : route.positions()) {
            path.add(cell.rotate(turns));
        }
        return List.copyOf(path);
    }

    @Override
    public Type<RouteViewerPayload> type() {
        return TYPE;
    }

    public record LockAnchor(BlockPos pos, int turns, long previewUntil) {
        private static final StreamCodec<RegistryFriendlyByteBuf, LockAnchor> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, LockAnchor::pos,
                ByteBufCodecs.fromCodec(Codec.intRange(0, 3)), LockAnchor::turns,
                ByteBufCodecs.VAR_LONG, LockAnchor::previewUntil,
                LockAnchor::new);

        public Direction facing() {
            return Direction.from2DDataValue(Direction.NORTH.get2DDataValue() + turns);
        }

        public BlockPos start() {
            return pos.relative(facing());
        }
    }
}

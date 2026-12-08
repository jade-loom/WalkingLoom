package dev.walkingloom;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public record PlaquePayload(List<String> lines) implements CustomPacketPayload {
    public static final Type<PlaquePayload> TYPE = new Type<>(WalkingLoom.id("plaque"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlaquePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(WorkshopPlaqueEntity.LINES_CODEC), PlaquePayload::lines, PlaquePayload::new);

    @Override
    public Type<PlaquePayload> type() {
        return TYPE;
    }
}

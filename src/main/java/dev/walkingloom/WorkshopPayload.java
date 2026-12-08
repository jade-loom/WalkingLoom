package dev.walkingloom;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record WorkshopPayload(int typeId, int value, int total) implements CustomPacketPayload {
    public static final int JOURNAL = 0;
    public static final int GAUGE = 1;
    public static final int SEAL = 2;
    public static final int CHAPTERS = 8;
    public static final Type<WorkshopPayload> TYPE = new Type<>(WalkingLoom.id("workshop"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WorkshopPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorkshopPayload::typeId, ByteBufCodecs.VAR_INT, WorkshopPayload::value,
            ByteBufCodecs.VAR_INT, WorkshopPayload::total, WorkshopPayload::new);

    @Override
    public Type<WorkshopPayload> type() {
        return TYPE;
    }
}

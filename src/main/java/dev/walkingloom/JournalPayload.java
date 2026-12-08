package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public record JournalPayload(int cleared, List<BlockPos> seals) implements CustomPacketPayload {
    public static final Type<JournalPayload> TYPE = new Type<>(WalkingLoom.id("journal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, JournalPayload::cleared,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(WorkshopPayload.CHAPTERS)), JournalPayload::seals,
            JournalPayload::new);

    @Override
    public Type<JournalPayload> type() {
        return TYPE;
    }
}

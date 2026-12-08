package dev.walkingloom;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item;

import java.util.List;

final class WorkshopJournalItem extends Item {
    WorkshopJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            List<BlockPos> seals = player.getItemInHand(hand).getOrDefault(WalkingLoom.JOURNAL_SEALS, List.of());
            int cleared = 0;
            for (var pos : seals) {
                var state = level.getBlockState(pos);
                if (!state.is(WalkingLoom.SHUTTLE_SEAL) || !state.getValue(ShuttleSealBlock.SEALED)) {
                    break;
                }
                cleared++;
            }
            if (ServerPlayNetworking.canSend(serverPlayer, JournalPayload.TYPE)) {
                ServerPlayNetworking.send(serverPlayer, new JournalPayload(cleared, seals));
            } else {
                ServerPlayNetworking.send(serverPlayer, new WorkshopPayload(WorkshopPayload.JOURNAL, cleared, seals.size()));
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }
}

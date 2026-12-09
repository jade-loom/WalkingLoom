package dev.walkingloom;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class ShuttleSealEntity extends BlockEntity {
    private @Nullable BlockPos trigger;
    private @Nullable RoomLoadout loadout;
    private int chapter;

    ShuttleSealEntity(BlockPos pos, BlockState state) {
        super(WalkingLoom.SHUTTLE_SEAL_ENTITY, pos, state);
    }

    void link(BlockPos lock, int room) {
        trigger = lock.immutable();
        chapter = room;
        setChanged();
    }

    void setLoadout(RoomLoadout loadout) {
        this.loadout = loadout;
        setChanged();
    }

    static void tick(Level level, BlockPos pos, BlockState state, ShuttleSealEntity seal) {
        if (!(level instanceof ServerLevel server) || seal.trigger == null) {
            return;
        }
        RoomHints.tick(server, pos, seal.chapter, seal.loadout);
        if (state.getValue(ShuttleSealBlock.SEALED) || !level.hasChunkAt(seal.trigger)) {
            return;
        }
        var trigger = level.getBlockState(seal.trigger);
        if (!WalkingLoom.isRouteLock(trigger) || !trigger.getValue(RouteLockBlock.POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(ShuttleSealBlock.SEALED, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.9F + seal.chapter * 0.13F);
        var payload = new WorkshopPayload(WorkshopPayload.SEAL, seal.chapter, WorkshopPayload.CHAPTERS);
        Vec3 center = Vec3.atCenterOf(pos);
        for (var player : server.players()) {
            if (player.distanceToSqr(center) < 24 * 24 && ServerPlayNetworking.canSend(player, WorkshopPayload.TYPE)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        trigger = input.read("trigger", BlockPos.CODEC).orElse(null);
        chapter = input.getIntOr("chapter", 0);
        loadout = input.read("loadout", RoomLoadout.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("trigger", BlockPos.CODEC, trigger);
        output.putInt("chapter", chapter);
        output.storeNullable("loadout", RoomLoadout.CODEC, loadout);
    }
}

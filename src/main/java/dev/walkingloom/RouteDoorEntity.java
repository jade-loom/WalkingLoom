package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

final class RouteDoorEntity extends BlockEntity {
    static final int LINK_RANGE = 64;

    private @Nullable BlockPos lockPos;
    private boolean holdOpen;

    RouteDoorEntity(BlockPos pos, BlockState state) {
        super(WalkingLoom.ROUTE_DOOR_ENTITY, pos, state);
    }

    void link(BlockPos lockPos, boolean holdOpen) {
        this.lockPos = lockPos.immutable();
        this.holdOpen = holdOpen;
        setChanged();
    }

    void tick(Level level, BlockPos pos, BlockState state) {
        boolean open = state.getValue(DoorBlock.OPEN);
        if (open && holdOpen || lockPos == null && !open) {
            return;
        }
        boolean pulsing = lockPos != null && level.hasChunkAt(lockPos)
                && level.getBlockEntity(lockPos) instanceof RouteLockEntity lock
                && lock.isPulsing(level.getGameTime());
        if (open != pulsing) {
            ((RouteDoorBlock) state.getBlock()).setOpenFromLock(level, pos, state, pulsing);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lockPos = input.read("lock", BlockPos.CODEC).orElse(null);
        holdOpen = input.getBooleanOr("hold_open", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("lock", BlockPos.CODEC, lockPos);
        output.putBoolean("hold_open", holdOpen);
    }
}

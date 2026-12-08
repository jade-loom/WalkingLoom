package dev.walkingloom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

final class RouteDoorBlock extends DoorBlock implements EntityBlock {
    private static final MapCodec<RouteDoorBlock> CODEC = simpleCodec(RouteDoorBlock::new);

    RouteDoorBlock(Properties properties) {
        super(BlockSetType.IRON, properties);
    }

    @Override
    public MapCodec<RouteDoorBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState placed = super.getStateForPlacement(context);
        return placed == null ? null : placed.setValue(POWERED, false).setValue(OPEN, false);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                   @Nullable Orientation orientation, boolean moved) {
        // Nearby redstone and other doors never operate the route latch.
    }

    @Override
    public void setOpen(@Nullable Entity source, Level level, BlockState state, BlockPos pos, boolean open) {
        // Vanilla door controls are bypassed. The block entity reads only its paired Route Lock.
    }

    void setOpenFromLock(Level level, BlockPos pos, BlockState state, boolean open) {
        super.setOpen(null, level, state, pos, open);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new RouteDoorEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel) || type != WalkingLoom.ROUTE_DOOR_ENTITY
                || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return (world, pos, doorState, entity) -> ((RouteDoorEntity) entity).tick(world, pos, doorState);
    }
}

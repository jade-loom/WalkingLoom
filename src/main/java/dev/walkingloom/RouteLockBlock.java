package dev.walkingloom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

final class RouteLockBlock extends BaseEntityBlock {
    static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final MapCodec<RouteLockBlock> CODEC = simpleCodec(RouteLockBlock::new);

    RouteLockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<RouteLockBlock> codec() {
        return CODEC;
    }

    static int clockwiseTurns(Direction facing) {
        return Math.floorMod(facing.get2DDataValue() - Direction.NORTH.get2DDataValue(), 4);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof RouteLockEntity lock) {
            if (state.is(WalkingLoom.BOUND_LOCK) && player.isShiftKeyDown()) {
                pairWithBanner(serverPlayer, lock);
            } else {
                RouteSessions.startAttempt(serverPlayer, lock, state.getValue(FACING));
            }
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void pairWithBanner(ServerPlayer player, RouteLockEntity lock) {
        if (lock.boundRoute() != null) {
            WalkingLoom.feedback(player, "bound_lock.already_paired");
        } else if (player.level().getBlockEntity(lock.getBlockPos().above()) instanceof RouteBannerEntity banner
                && banner.route() != null) {
            lock.bind(banner.route());
            WalkingLoom.feedback(player, "bound_lock.paired");
        } else {
            WalkingLoom.feedback(player, "lock.banner");
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RouteLockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel && state.getValue(POWERED)
                ? createTickerHelper(type, WalkingLoom.LOCK_ENTITY, RouteLockEntity::tick)
                : null;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (state.getValue(POWERED)) {
            level.updateNeighborsAt(pos, this);
        }
    }
}

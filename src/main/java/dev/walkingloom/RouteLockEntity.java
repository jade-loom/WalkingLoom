package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

final class RouteLockEntity extends BlockEntity {
    private static final int PULSE_TICKS_PER_MOVE = 10;
    private long pulseUntil;
    private @Nullable Route boundRoute;

    RouteLockEntity(BlockPos pos, BlockState state) {
        super(WalkingLoom.LOCK_ENTITY, pos, state);
    }

    @Nullable Route boundRoute() {
        return boundRoute;
    }

    void bind(Route route) {
        boundRoute = route;
        setChanged();
    }

    boolean accepts(Route route) {
        return !getBlockState().is(WalkingLoom.BOUND_LOCK)
                || boundRoute != null && boundRoute.matchesAtLeastEightyPercent(route);
    }

    boolean isPulsing(long gameTime) {
        return pulseUntil > gameTime;
    }

    void pulse(Route route) {
        Level level = getLevel();
        if (level == null) {
            return;
        }
        pulseUntil = Math.max(pulseUntil, level.getGameTime() + (long) route.size() * PULSE_TICKS_PER_MOVE);
        setChanged();
        BlockState state = getBlockState();
        if (!state.getValue(RouteLockBlock.POWERED)) {
            level.setBlock(worldPosition, state.setValue(RouteLockBlock.POWERED, true), Block.UPDATE_ALL);
        }
        level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    static void tick(Level level, BlockPos pos, BlockState state, RouteLockEntity lock) {
        if (state.getValue(RouteLockBlock.POWERED) && level.getGameTime() >= lock.pulseUntil) {
            lock.pulseUntil = 0;
            lock.setChanged();
            level.setBlock(pos, state.setValue(RouteLockBlock.POWERED, false), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        pulseUntil = input.getLongOr("pulse_until", 0);
        boundRoute = input.read("bound_route", Route.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (pulseUntil != 0) {
            output.putLong("pulse_until", pulseUntil);
        }
        output.storeNullable("bound_route", Route.CODEC, boundRoute);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        if (getBlockState().is(WalkingLoom.BOUND_LOCK)) {
            boundRoute = components.get(WalkingLoom.ROUTE);
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(WalkingLoom.ROUTE, boundRoute);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("bound_route");
    }
}

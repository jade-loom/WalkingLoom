package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static dev.walkingloom.WalkingLoom.feedback;

public final class RouteSessions {
    private static final int ATTEMPT_TICKS = 20 * 60 * 2;
    private static final Map<ServerPlayer, Recording> RECORDINGS = new IdentityHashMap<>();
    private static final Map<ServerPlayer, Attempt> ATTEMPTS = new IdentityHashMap<>();

    private RouteSessions() {}

    static void useSpool(ServerPlayer player, ItemStack stack) {
        Recording current = RECORDINGS.get(player);
        Route saved = stack.get(WalkingLoom.ROUTE);
        boolean sameSpool = current != null && ownsRecording(player, stack);
        if (player.isShiftKeyDown()) {
            if (sameSpool) {
                discardRecording(player, current, stack);
            }
            if (sameSpool || saved != null || stack.has(WalkingLoom.RECORDING)) {
                stack.remove(WalkingLoom.RECORDING);
                stack.remove(WalkingLoom.ROUTE);
                feedback(player, "record.cleared");
            }
            return;
        }
        if (saved != null) {
            feedback(player, "record.saved_hint");
        } else if (sameSpool) {
            if (sampleRecording(player, current)) {
                discardRecording(player, current, stack);
                if (current.positions.size() < Route.MIN_MOVES) {
                    feedback(player, "record.short");
                } else {
                    Route route = Route.of(current.positions);
                    stack.set(WalkingLoom.ROUTE, route);
                    feedback(player, "record.done", route.size());
                }
            }
        } else if (current != null) {
            feedback(player, "record.other_spool");
        } else if (!canStart(player)) {
            feedback(player, "record.ground");
        } else {
            String token = UUID.randomUUID().toString();
            stack.set(WalkingLoom.RECORDING, token);
            RECORDINGS.put(player, new Recording(new Walk(player), token, stack));
            feedback(player, "record.start", Route.MAX_MOVES);
        }
    }

    static boolean ownsRecording(ServerPlayer player, ItemStack stack) {
        Recording current = RECORDINGS.get(player);
        return current != null && stack.getItem() instanceof RouteSpoolItem
                && current.token.equals(stack.get(WalkingLoom.RECORDING));
    }

    static void startAttempt(ServerPlayer player, RouteLockEntity lock, Direction facing) {
        ServerLevel level = player.level();
        BlockPos lockPos = lock.getBlockPos();
        if (!(level.getBlockEntity(lockPos.above()) instanceof RouteBannerEntity banner) || banner.route() == null) {
            feedback(player, "lock.banner");
            return;
        }
        Route route = banner.route();
        if (!lock.accepts(route)) {
            feedback(player, lock.boundRoute() == null ? "bound_lock.bind_hint" : "bound_lock.wrong_route");
            return;
        }
        if (!player.blockPosition().equals(lockPos.relative(facing)) || !canStart(player)) {
            feedback(player, "lock.start_square");
            return;
        }
        ATTEMPTS.put(player, new Attempt(new Walk(player), lock, banner, route, facing,
                level.getGameTime() + ATTEMPT_TICKS));
        feedback(player, "lock.start");
    }

    static void tick(ServerPlayer player) {
        Recording recording = RECORDINGS.get(player);
        if (recording != null) {
            sampleRecording(player, recording);
        }
        Attempt attempt = ATTEMPTS.get(player);
        if (attempt != null) {
            sampleAttempt(player, attempt);
        }
    }

    static void clear(ServerPlayer player) {
        Recording current = RECORDINGS.get(player);
        if (current != null) {
            discardRecording(player, current, findSpool(player, current));
        }
        ATTEMPTS.remove(player);
    }

    public static void interrupt(ServerPlayer player) {
        boolean recording = RECORDINGS.containsKey(player);
        boolean attempting = ATTEMPTS.containsKey(player);
        clear(player);
        if (recording) {
            feedback(player, "record.interrupted");
        } else if (attempting) {
            feedback(player, "lock.retry");
        }
    }

    private static boolean sampleRecording(ServerPlayer player, Recording recording) {
        ItemStack spool = findSpool(player, recording);
        if (spool == null || !canWalk(player, recording.walk.level)) {
            discardRecording(player, recording, spool);
            feedback(player, "record.interrupted");
            return false;
        }
        Sample sample = recording.walk.sample(player);
        if (sample == Sample.INVALID || sample == Sample.MOVED && recording.positions.size() == Route.MAX_MOVES) {
            discardRecording(player, recording, spool);
            feedback(player, "record.invalid");
            return false;
        }
        if (sample == Sample.MOVED) {
            recording.positions.add(recording.walk.relative);
        }
        if (sample == Sample.MOVED || recording.walk.level.getGameTime() % 30 == 0) {
            feedback(player, "record.progress", recording.positions.size(), Route.MAX_MOVES);
        }
        return true;
    }

    private static void sampleAttempt(ServerPlayer player, Attempt attempt) {
        ServerLevel level = attempt.walk.level;
        BlockPos lockPos = attempt.lock.getBlockPos();
        boolean stale = !canWalk(player, level) || level.getGameTime() >= attempt.expires
                || !level.hasChunkAt(lockPos) || level.getBlockEntity(lockPos) != attempt.lock
                || attempt.lock.getBlockState().getValue(RouteLockBlock.FACING) != attempt.facing
                || attempt.lock.boundRoute() != attempt.reference
                || level.getBlockEntity(lockPos.above()) != attempt.banner || attempt.banner.route() != attempt.route;
        if (stale) {
            failAttempt(player);
            return;
        }
        Sample sample = attempt.walk.sample(player);
        if (sample == Sample.INVALID || sample == Sample.MOVED
                && !attempt.route.matchesMove(attempt.nextMove, attempt.clockwiseTurns, attempt.walk.delta)) {
            failAttempt(player);
        } else if (sample == Sample.MOVED && ++attempt.nextMove == attempt.route.size()) {
            ATTEMPTS.remove(player);
            attempt.lock.pulse(attempt.route);
            feedback(player, "lock.done");
        }
    }

    private static void failAttempt(ServerPlayer player) {
        ATTEMPTS.remove(player);
        feedback(player, "lock.retry");
    }

    private static @Nullable ItemStack findSpool(ServerPlayer player, Recording recording) {
        ItemStack carried = player.containerMenu.getCarried();
        if (recording.token.equals(carried.get(WalkingLoom.RECORDING))) {
            return carried;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (recording.token.equals(stack.get(WalkingLoom.RECORDING))) {
                return stack;
            }
        }
        return null;
    }

    private static void discardRecording(ServerPlayer player, Recording recording, @Nullable ItemStack held) {
        RECORDINGS.remove(player);
        recording.originalStack.remove(WalkingLoom.RECORDING);
        if (held != null) {
            held.remove(WalkingLoom.RECORDING);
        }
    }

    private static boolean canWalk(ServerPlayer player, ServerLevel level) {
        return player.isAlive() && player.level() == level && !player.isSpectator() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isPassenger() && !player.isSwimming() && !player.isInLiquid();
    }

    private static boolean canStart(ServerPlayer player) {
        return canWalk(player, player.level()) && player.onGround() && feetAtBlockHeight(player)
                && fullFloor(player.level(), player.blockPosition().below());
    }

    private static boolean feetAtBlockHeight(ServerPlayer player) {
        return Math.abs(player.getY() - player.blockPosition().getY()) < 0.0001;
    }

    private static boolean fullFloor(ServerLevel level, BlockPos support) {
        return Block.isShapeFullBlock(level.getBlockState(support).getCollisionShape(level, support));
    }

    private enum Sample {
        STILL, MOVED, INVALID
    }

    private static final class Walk {
        private final ServerLevel level;
        private final BlockPos origin;
        private Route.Cell relative = Route.Cell.ORIGIN;
        private Route.Cell delta = Route.Cell.ORIGIN;

        private Walk(ServerPlayer player) {
            level = player.level();
            origin = player.blockPosition();
        }

        private Sample sample(ServerPlayer player) {
            if (!player.onGround()) {
                return Sample.STILL;
            }
            BlockPos feet = player.blockPosition();
            boolean blockHeight = feetAtBlockHeight(player);
            if (!blockHeight || !fullFloor(level, feet.below())) {
                // A server movement update may report on-ground before the position settles onto the surface.
                AABB body = player.getBoundingBox();
                AABB sole = new AABB(body.minX, body.minY - 0.0001, body.minZ, body.maxX, body.minY, body.maxZ);
                if (!level.getBlockCollisions(player, sole).iterator().hasNext()) {
                    return Sample.STILL;
                }
                // At a ledge the hitbox may touch a full block outside the column containing its center.
                boolean atEdge = blockHeight && player.mainSupportingBlockPos
                        .filter(support -> support.getY() == feet.getY() - 1 && fullFloor(level, support))
                        .isPresent();
                return atEdge ? Sample.STILL : Sample.INVALID;
            }
            Route.Cell next = new Route.Cell(feet.getX() - origin.getX(), feet.getY() - origin.getY(), feet.getZ() - origin.getZ());
            if (next.equals(relative)) {
                return Sample.STILL;
            }
            Route.Cell step = next.minus(relative);
            if (!next.withinBounds() || !step.isWalkingMove()) {
                return Sample.INVALID;
            }
            relative = next;
            delta = step;
            return Sample.MOVED;
        }
    }

    private record Recording(Walk walk, String token, ItemStack originalStack, List<Route.Cell> positions) {
        private Recording(Walk walk, String token, ItemStack originalStack) {
            this(walk, token, originalStack, new ArrayList<>());
        }
    }

    private static final class Attempt {
        private final Walk walk;
        private final RouteLockEntity lock;
        private final RouteBannerEntity banner;
        private final Route route;
        private final @Nullable Route reference;
        private final Direction facing;
        private final int clockwiseTurns;
        private final long expires;
        private int nextMove;

        private Attempt(Walk walk, RouteLockEntity lock, RouteBannerEntity banner, Route route, Direction facing, long expires) {
            this.walk = walk;
            this.lock = lock;
            this.banner = banner;
            this.route = route;
            this.reference = lock.boundRoute();
            this.facing = facing;
            this.expires = expires;
            clockwiseTurns = RouteLockBlock.clockwiseTurns(facing);
        }
    }
}

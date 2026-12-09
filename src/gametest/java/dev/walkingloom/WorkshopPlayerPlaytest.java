package dev.walkingloom;

import dev.walkingloom.client.RouteViewerScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.walkingloom.EscapeRooms.*;
import static dev.walkingloom.FirstRoomWorkshop.*;

/** Replays the shipped campaign with player inputs after the world is generated. */
final class WorkshopPlayerPlaytest {
    private final ClientGameTestContext context;
    private String section = "arrival";

    WorkshopPlayerPlaytest(ClientGameTestContext context) {
        this.context = context;
    }

    void play() {
        try {
            checkTooltips();
            readJournal();
            section = "weaving practice";
            weave(PRACTICE_RECORD, PRACTICE_LOOM, FIRST, 1, 3);
            navigate(SPOOL_LOCK.north());
            mount(SPOOL_LOCK);
            attempt(SPOOL_LOCK, Direction.NORTH, FIRST);
            cross(FIRST_GATE);

            section = "bound-key practice";
            readJournal();
            navigate(BOUND.north());
            select(2);
            use(BOUND);
            context.waitFor(client -> client.screen != null);
            context.takeScreenshot("player-bound-practice-gauge");
            context.runOnClient(client -> client.screen.onClose());
            readBanner(BOUND);
            select(8);
            use(BOUND);
            walk(BOUND.north(), PRACTICE_WRONG, Direction.NORTH);
            require(!open(SECOND_GATE), "Rejected practice key opened its gate");
            navigate(BOUND.north());
            removeKey(BOUND, 1);
            select(3);
            mount(BOUND);
            attempt(BOUND, Direction.NORTH, PRACTICE_MATCH);
            cross(SECOND_GATE);

            section = "repair practice";
            navigate(REPAIR_SOCKET.above().south());
            select(1);
            useTop(REPAIR_SOCKET);
            step(REPAIR_SOCKET.above(2));
            step(REPAIR_SOCKET.above().south());
            select(2);
            breakAt(REPAIR_SOCKET.above());
            navigate(SPAWN.atY(FEET).north(30));

            solve(ROOMS.get(0), FIRST);
            solve(ROOMS.get(1), HIGH);

            section = "Iona's Bench";
            weave(RECORD_START, LOOM, WEAVE, 1, 2);
            Room bench = ROOMS.get(2);
            navigate(bench.start());
            mount(bench.lock());
            solve(bench, WEAVE);

            Room gallery = ROOMS.get(3);
            section = gallery.name();
            navigate(gallery.start());
            removeKey(gallery.lock(), 1);
            select(2);
            mount(gallery.lock());
            solve(gallery, MATCH);

            Room east = ROOMS.get(4);
            section = east.name();
            select(1);
            navigate(FIRST_SOCKET.above().east());
            useTop(FIRST_SOCKET);
            navigate(SECOND_SOCKET.above().east());
            useTop(SECOND_SOCKET);
            solve(east, EAST);

            playMill();
        } catch (RuntimeException | AssertionError failure) {
            context.takeScreenshot("player-playtest-stopped");
            throw new IllegalStateException("Player playtest stopped in " + section + " at " + feet(), failure);
        }
    }

    void resumeAtEastGate() {
        try {
            section = "The East Gate";
            cross(ROOMS.get(4).door());
            System.out.println("PLAYER PLAYTEST: cleared " + section);
            playMill();
        } catch (RuntimeException | AssertionError failure) {
            context.takeScreenshot("player-playtest-stopped");
            throw new IllegalStateException("Player playtest stopped in " + section + " at " + feet(), failure);
        }
    }

    private void playMill() {
        section = "The Tension Bridge";
        for (BlockPos plate : MillRooms.BRIDGES) {
            BlockPos lever = MillRooms.bridgeLever(plate);
            navigate(lever.east());
            select(8);
            use(lever);
            context.waitFor(client -> client.level.getBlockState(lever).getValue(LeverBlock.POWERED), 30);
        }
        solve(ROOMS.get(5), FIRST);

        Room winding = ROOMS.get(6);
        section = winding.name();
        reverse(winding);
        solve(winding, MATCH);

        section = "The Shuttle Relay";
        attempt(MillRooms.RELAY_LOCK, Direction.NORTH, MillRooms.RELAY);
        cross(MillRooms.RELAY_DOOR);
        Room finale = ROOMS.getLast();
        reverse(finale);
        solve(finale, MillRooms.FINALE);
        readJournal();
        context.takeScreenshot("player-keeper-landing");
        System.out.println("PLAYER PLAYTEST: reached the Keeper's Landing using normal movement and interactions");
    }

    private void checkTooltips() {
        context.runOnClient(client -> {
            for (Item item : BuiltInRegistries.ITEM) {
                if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(WalkingLoom.ID)) {
                    continue;
                }
                String key = "guide." + item.getDescriptionId();
                require(Language.getInstance().has(key), "Missing item guide " + key);
                String guide = Language.getInstance().getOrDefault(key);
                require(new ItemStack(item).getTooltipLines(Item.TooltipContext.of(client.level), client.player,
                        TooltipFlag.NORMAL).stream().anyMatch(line -> line.getString().equals(guide)),
                        "Item guide did not appear in the tooltip: " + key);
            }
        });
    }

    private void readJournal() {
        select(0);
        useAir();
        context.waitFor(client -> client.screen != null && client.screen.getTitle().getString().equals("Keeper’s Journal"), 40);
        context.takeScreenshot("player-journal");
        context.runOnClient(client -> client.screen.onClose());
    }

    private void weave(BlockPos start, BlockPos loom, Route route, int spoolSlot, int bannerSlot) {
        navigate(start);
        select(spoolSlot);
        useAir();
        context.waitFor(client -> client.player.getMainHandItem().has(WalkingLoom.RECORDING), 40);
        walk(start, route, Direction.NORTH);
        useAir();
        context.waitFor(client -> route.equals(client.player.getMainHandItem().get(WalkingLoom.ROUTE)), 40);
        navigate(loom.west());
        select(bannerSlot);
        context.getInput().pressKey(options -> options.keySwapOffhand);
        select(spoolSlot);
        sneakUse(loom, Vec3.atCenterOf(loom));
        int keySlot = context.computeOnClient(client -> {
            for (int i = 0; i < 9; i++) {
                if (client.player.getInventory().getItem(i).is(WalkingLoom.BANNER_ITEM)) {
                    return i;
                }
            }
            return -1;
        });
        require(keySlot >= 0, "The woven key didn't reach the hotbar");
        select(keySlot);
    }

    private void solve(Room room, Route route) {
        section = room.name();
        attempt(room.lock(), room.facing(), route);
        cross(room.door());
        System.out.println("PLAYER PLAYTEST: cleared " + section);
    }

    private void reverse(Room room) {
        navigate(room.start());
        select(1);
        use(room.lock().above());
    }

    private void mount(BlockPos lock) {
        sneakUse(lock, Vec3.atBottomCenterOf(lock.above()).subtract(0, 0.001, 0));
        context.waitFor(client -> client.level.getBlockState(lock.above()).is(WalkingLoom.BANNER), 30);
    }

    private void removeKey(BlockPos lock, int slot) {
        select(slot);
        breakAt(lock.above());
    }

    private void readBanner(BlockPos lock) {
        select(8);
        use(lock.above());
        context.waitForScreen(RouteViewerScreen.class);
        if (lock.equals(MillRooms.RELAY_LOCK)) {
            context.takeScreenshot("player-relay-map");
        }
        context.clickScreenButton("viewer.walkingloom.close");
        context.waitForScreen(null);
        if (lock.equals(MillRooms.RELAY_LOCK)) {
            context.runOnClient(client -> {
                client.player.setYRot(90);
                client.player.setXRot(28);
            });
            context.waitTicks(2);
            context.takeScreenshot("player-relay-floor-preview");
        }
    }

    private void attempt(BlockPos lock, Direction facing, Route route) {
        BlockPos start = lock.relative(facing);
        navigate(start);
        readBanner(lock);
        use(lock);
        walk(start, route, facing);
    }

    private void cross(BlockPos door) {
        context.waitFor(client -> open(client.level, door), 40);
        navigate(door.south());
        context.runOnClient(client -> {
            client.player.setYRot(180);
            client.player.setXRot(0);
        });
        double center = door.getX() + 0.58;
        var input = context.getInput();
        input.holdKey(options -> options.keyShift);
        try {
            context.waitTicks(4);
            for (int attempt = 0; attempt < 12; attempt++) {
                double x = context.computeOnClient(client -> client.player.getX());
                if (Math.abs(x - center) < 0.045) {
                    break;
                }
                if (x < center) {
                    input.holdKeyFor(options -> options.keyRight, 1);
                } else {
                    input.holdKeyFor(options -> options.keyLeft, 1);
                }
                context.waitTicks(4);
            }
        } finally {
            input.releaseKey(options -> options.keyShift);
        }
        context.getInput().holdKey(options -> options.keyUp);
        try {
            context.waitFor(client -> client.player.getBlockZ() < door.getZ(), 40);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
        context.waitTicks(4);
    }

    private boolean open(BlockPos door) {
        return context.computeOnClient(client -> open(client.level, door));
    }

    private static boolean open(ClientLevel level, BlockPos door) {
        var state = level.getBlockState(door);
        return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN);
    }

    private void walk(BlockPos start, Route route, Direction facing) {
        for (Route.Cell cell : route.positions()) {
            step(at(start, cell.rotate(RouteLockBlock.clockwiseTurns(facing))));
        }
    }

    private void navigate(BlockPos target) {
        List<BlockPos> path = context.computeOnClient(client -> path(client.level, client.player.blockPosition(), target));
        require(path != null, "No accessible path to " + target);
        for (BlockPos next : path) {
            step(next);
        }
    }

    private static List<BlockPos> path(ClientLevel level, BlockPos start, BlockPos target) {
        var queue = new ArrayDeque<BlockPos>();
        Map<BlockPos, BlockPos> visited = new HashMap<>();
        queue.add(start);
        visited.put(start, start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            if (pos.equals(target)) {
                var steps = new ArrayList<BlockPos>();
                while (!pos.equals(start)) {
                    steps.add(pos);
                    pos = visited.get(pos);
                }
                Collections.reverse(steps);
                return steps;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int rise : new int[]{0, -1, 1}) {
                    BlockPos next = pos.relative(side).above(rise);
                    if (next.getY() < FEET || next.getY() > FEET + 1 || next.getX() < 1 || next.getX() > 15
                            || next.getZ() < -120 || next.getZ() > 49 || visited.containsKey(next)
                            || !standable(level, next)) {
                        continue;
                    }
                    visited.put(next, pos);
                    queue.addLast(next);
                }
            }
        }
        return null;
    }

    private static boolean standable(ClientLevel level, BlockPos pos) {
        return clear(level, pos) && clear(level, pos.above())
                && Block.isShapeFullBlock(level.getBlockState(pos.below()).getCollisionShape(level, pos.below()));
    }

    private static boolean clear(ClientLevel level, BlockPos pos) {
        return open(level, pos) || level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private void step(BlockPos target) {
        if (feet().equals(target)) {
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(target);
        boolean jump = target.getY() > feet().getY();
        context.runOnClient(client -> {
            Vec3 delta = center.subtract(client.player.position());
            client.player.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            client.player.setXRot(0);
        });
        if (jump) {
            context.getInput().holdKey(options -> options.keyJump);
        }
        context.getInput().holdKey(options -> options.keyUp);
        try {
            context.waitFor(client -> Math.hypot(client.player.getX() - center.x, client.player.getZ() - center.z) < 0.30, 30);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
            if (jump) {
                context.getInput().releaseKey(options -> options.keyJump);
            }
        }
        context.waitFor(client -> client.player.onGround() && client.player.blockPosition().equals(target), 25);
        context.waitTicks(2);
    }

    private BlockPos feet() {
        return context.computeOnClient(client -> client.player.blockPosition());
    }

    private void select(int slot) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
        context.waitTick();
    }

    private void useAir() {
        context.runOnClient(client -> client.player.setXRot(-80));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(2);
    }

    private void use(BlockPos pos) {
        Vec3 target = context.computeOnClient(client -> {
            var shape = client.level.getBlockState(pos).getShape(client.level, pos);
            return shape.isEmpty() ? Vec3.atCenterOf(pos) : Vec3.atLowerCornerOf(pos).add(shape.bounds().getCenter());
        });
        aim(pos, target);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(2);
    }

    private void useTop(BlockPos pos) {
        aim(pos, Vec3.atBottomCenterOf(pos.above()).subtract(0, 0.001, 0));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(2);
    }

    private void sneakUse(BlockPos pos, Vec3 target) {
        context.getInput().holdKey(options -> options.keyShift);
        try {
            context.waitTick();
            aim(pos, target);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(2);
        } finally {
            context.getInput().releaseKey(options -> options.keyShift);
        }
    }

    private void breakAt(BlockPos pos) {
        aim(pos, Vec3.atCenterOf(pos));
        context.getInput().holdKey(options -> options.keyAttack);
        try {
            context.waitFor(client -> client.level.isEmptyBlock(pos), 55);
        } finally {
            context.getInput().releaseKey(options -> options.keyAttack);
        }
    }

    private void aim(BlockPos pos, Vec3 target) {
        context.runOnClient(client -> {
            Vec3 delta = target.subtract(client.player.getEyePosition());
            client.player.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            client.player.setXRot((float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z))));
        });
        context.waitFor(client -> client.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos), 20);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }
}

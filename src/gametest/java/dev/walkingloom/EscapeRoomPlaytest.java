package dev.walkingloom;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static dev.walkingloom.EscapeRooms.*;

final class EscapeRoomPlaytest {
    private EscapeRoomPlaytest() {}

    static void verify(ClientGameTestContext context, TestServerContext server, boolean legacy) {
        if (!legacy) {
            openJournal(context, server, "last-shuttle-journal");
        }
        Room first = ROOMS.getFirst();
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(player, first.lock().above(), Direction.SOUTH);
        });
        captureScreen(context, "Route Banner", "last-shuttle-route-map");
        server.runOnServer(game -> complete(game.getPlayerList().getPlayers().getFirst(), first, FIRST));
        walkThroughDoor(context, server, first);

        Room high = ROOMS.get(1);
        server.runOnServer(game -> complete(game.getPlayerList().getPlayers().getFirst(), high, HIGH));
        walkThroughDoor(context, server, high);

        Room loomRoom = ROOMS.get(2);
        server.runOnServer(game -> recordAndWeave(game.getPlayerList().getPlayers().getFirst()));
        context.waitTicks(6);
        server.runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            require(player.getMainHandItem().has(DataComponents.CAN_PLACE_ON),
                    "The Adventure player cannot place the freshly woven key");
            placeKey(player, loomRoom, WEAVE);
            complete(player, loomRoom, WEAVE);
        });
        walkThroughDoor(context, server, loomRoom);

        Room comparison = ROOMS.get(3);
        if (!legacy) {
            inspectLock(context, server, comparison, "last-shuttle-lens-rejected");
        }
        server.runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            complete(player, comparison, REJECT);
            require(legacy || !player.level().getBlockState(comparison.lock()).getValue(RouteLockBlock.POWERED),
                    "The 60% key powered the lock");
        });
        context.waitTicks(3);
        server.runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            require(!isOpen(player.level(), comparison), "The 60% key opened the gate");
            move(player, comparison.start());
            player.setItemInHand(InteractionHand.MAIN_HAND, supply(player.level(), MATCH_BARREL, 0));
            require(player.gameMode.destroyBlock(comparison.lock().above()), "Banner shears could not remove the red key");
            player.setItemInHand(InteractionHand.MAIN_HAND, supply(player.level(), MATCH_BARREL, 1));
            placeKey(player, comparison, MATCH);
        });
        if (!legacy) {
            inspectLock(context, server, comparison, "last-shuttle-lens-accepted");
        }
        server.runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            complete(player, comparison, MATCH);
        });
        walkThroughDoor(context, server, comparison);

        Room east = ROOMS.getLast();
        server.runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, supply(player.level(), EAST_BARREL, 0));
            click(player, FIRST_SOCKET, Direction.UP);
            click(player, SECOND_SOCKET, Direction.UP);
            require(player.level().getBlockState(FIRST_SOCKET.above()).is(Blocks.SMOOTH_SANDSTONE)
                    && player.level().getBlockState(SECOND_SOCKET.above()).is(Blocks.SMOOTH_SANDSTONE),
                    "The Adventure player could not cap both gold sockets");
            complete(player, east, EAST);
            for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class,
                    new AABB(1, FEET, -64, 16, FEET + 5, 16))) {
                item.discard();
            }
        });
        walkThroughDoor(context, server, east);
        if (legacy) {
            context.takeScreenshot("last-shuttle-classic-finish");
        } else {
            openJournal(context, server, "last-shuttle-finish");
        }
    }

    private static void openJournal(ClientGameTestContext context, TestServerContext server, String screenshot) {
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var journal = journal();
            player.setItemInHand(InteractionHand.MAIN_HAND, journal);
            player.gameMode.useItem(player, player.level(), journal, InteractionHand.MAIN_HAND);
        });
        captureScreen(context, "Keeper’s Journal", screenshot);
    }

    private static void inspectLock(ClientGameTestContext context, TestServerContext server, Room room, String screenshot) {
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, supply(player.level(), MATCH_BARREL, 3));
            click(player, room.lock(), room.facing());
        });
        captureScreen(context, "Tension Lens", screenshot);
    }

    private static void captureScreen(ClientGameTestContext context, String title, String screenshot) {
        context.waitFor(client -> client.screen != null && client.screen.getTitle().getString().equals(title), 40);
        context.takeScreenshot(screenshot);
        context.runOnClient(client -> client.screen.onClose());
    }

    private static void recordAndWeave(ServerPlayer player) {
        var level = player.level();
        player.setItemInHand(InteractionHand.MAIN_HAND, supply(level, WEAVE_BARREL, 0));
        ItemStack spool = player.getMainHandItem();
        move(player, RECORD_START);
        player.gameMode.useItem(player, level, spool, InteractionHand.MAIN_HAND);
        walk(player, RECORD_START, WEAVE, 0);
        player.gameMode.useItem(player, level, spool, InteractionHand.MAIN_HAND);
        require(WEAVE.equals(spool.get(WalkingLoom.ROUTE)), "The recording track did not produce the bench route");
        move(player, LOOM.west());
        player.setItemInHand(InteractionHand.OFF_HAND, supply(level, WEAVE_BARREL, 1));
        player.setShiftKeyDown(true);
        click(player, LOOM, Direction.WEST);
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item.is(WalkingLoom.BANNER_ITEM)) {
                inventory.setItem(i, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, item);
                return;
            }
        }
        throw new IllegalStateException("The loom did not produce a route banner");
    }

    private static void placeKey(ServerPlayer player, Room room, Route expected) {
        move(player, room.start());
        player.setShiftKeyDown(true);
        click(player, room.lock(), Direction.UP);
        player.setShiftKeyDown(false);
        require(player.level().getBlockEntity(room.lock().above()) instanceof RouteBannerEntity banner
                && expected.equals(banner.route()), "Could not place the key in room " + room.number());
    }

    private static void complete(ServerPlayer player, Room room, Route route) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        move(player, room.start());
        click(player, room.lock(), room.facing());
        walk(player, room.start(), route, RouteLockBlock.clockwiseTurns(room.facing()));
    }

    private static void walk(ServerPlayer player, BlockPos start, Route route, int turns) {
        for (Route.Cell cell : route.positions()) {
            BlockPos feet = at(start, cell.rotate(turns));
            var level = player.level();
            require(Block.isShapeFullBlock(level.getBlockState(feet.below()).getCollisionShape(level, feet.below())),
                    "Route has no footing at " + feet);
            require(level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                            && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty(),
                    "Route is obstructed at " + feet);
            move(player, feet);
        }
    }

    private static void move(ServerPlayer player, BlockPos pos) {
        player.setPos(Vec3.atBottomCenterOf(pos));
        player.setOnGround(true);
        RouteSessions.tick(player);
    }

    private static void click(ServerPlayer player, BlockPos pos, Direction face) {
        Vec3 hit = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, face, pos, false));
    }

    private static ItemStack supply(ServerLevel level, BlockPos barrel, int slot) {
        return ((BarrelBlockEntity) level.getBlockEntity(barrel)).getItem(slot).copy();
    }

    private static void walkThroughDoor(ClientGameTestContext context, TestServerContext server, Room room) {
        context.waitFor(client -> isOpen(client.level, room), 30);
        server.runCommand("tp @p 8.5 64 " + (room.exitZ() + 1.5) + " 180 0");
        context.waitFor(client -> client.player.getBlockZ() == room.exitZ() + 1);
        context.getInput().holdKey(options -> options.keyUp);
        try {
            context.waitFor(client -> client.player.getBlockZ() < room.exitZ(), 50);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }

    private static boolean isOpen(net.minecraft.world.level.Level level, Room room) {
        var state = level.getBlockState(room.door());
        return (state.is(Blocks.IRON_DOOR) || state.is(WalkingLoom.ROUTE_DOOR)) && state.getValue(DoorBlock.OPEN)
                && level.getBlockState(room.door().above()).getValue(DoorBlock.OPEN);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }
}

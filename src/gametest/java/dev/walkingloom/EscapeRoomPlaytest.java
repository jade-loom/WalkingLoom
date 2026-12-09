package dev.walkingloom;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import static dev.walkingloom.EscapeRooms.*;
import static dev.walkingloom.FirstRoomWorkshop.*;

final class EscapeRoomPlaytest {
    private EscapeRoomPlaytest() {}

    static void verify(ClientGameTestContext context, TestServerContext server, boolean legacy) {
        if (!legacy) {
            server.runOnServer(game -> {
                var level = game.overworld();
                for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, FEET, -121), new BlockPos(16, FEET + 5, 50))) {
                    require(!level.getBlockState(pos).is(Blocks.BARREL), "Unexpected supply barrel at " + pos);
                }
            });
            context.waitFor(client -> client.player.getInventory().getItem(1).is(WalkingLoom.SPOOL)
                    && client.player.getInventory().getItem(2).is(WalkingLoom.WORKSHOP_SPOOL), 40);
            verifyTimedHints(context, server);
            verifyFirstRoomWorkshop(context, server);
        }
        Room first = ROOMS.getFirst();
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(player, first.lock().above(), Direction.SOUTH);
        });
        captureScreen(context, "Route Banner", "last-shuttle-route-map");
        server.runOnServer(game -> complete(game.getPlayerList().getPlayers().getFirst(), first, FIRST));
        if (!legacy) {
            context.waitFor(client -> client.level.getBlockState(first.latch()).getValue(ShuttleSealBlock.SEALED), 40);
            server.runCommand("tp @p 7.5 64 8.5 180 0");
            context.waitFor(client -> RoomHints.inRoom(client.player, first.latch()), 40);
            useJournal(server);
            context.waitFor(client -> client.screen != null && client.screen.getTitle().getString().equals("Keeper’s Journal"), 40);
            context.runOnClient(client -> {
                require(!journalButton(client.screen, "‹").active && journalButton(client.screen, "›").active,
                        "The journal skipped the occupied room after its seal was cleared");
                client.screen.onClose();
            });
        }
        walkThroughDoor(context, server, first);

        Room high = ROOMS.get(1);
        server.runOnServer(game -> complete(game.getPlayerList().getPlayers().getFirst(), high, HIGH));
        walkThroughDoor(context, server, high);

        Room loomRoom = ROOMS.get(2);
        if (!legacy) {
            context.waitFor(client -> client.player.getInventory().getItem(1).is(WalkingLoom.WORKSHOP_SPOOL), 40);
        }
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            recordAndWeave(player, supplies(player, legacy, WEAVE_BARREL, 0), supplies(player, legacy, WEAVE_BARREL, 1),
                    RECORD_START, LOOM, WEAVE);
        });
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
            context.waitFor(client -> client.player.getInventory().getItem(4).is(WalkingLoom.LENS), 40);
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
            player.setItemInHand(InteractionHand.MAIN_HAND, supplies(player, legacy, MATCH_BARREL, 0));
            require(player.gameMode.destroyBlock(comparison.lock().above()), "Banner shears could not remove the red key");
            player.setItemInHand(InteractionHand.MAIN_HAND, supplies(player, legacy, MATCH_BARREL, 1));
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

        Room east = ROOMS.get(4);
        if (!legacy) {
            context.waitFor(client -> client.player.getInventory().getItem(1).is(Items.SMOOTH_SANDSTONE), 40);
        }
        server.runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, supplies(player, legacy, EAST_BARREL, 0));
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
            verifyMill(context, server);
            openJournal(context, server, "last-shuttle-finish");
        }
    }

    private static void verifyMill(ClientGameTestContext context, TestServerContext server) {
        Room bridgeRoom = ROOMS.get(5);
        context.takeScreenshot("mill-tension-bridge");
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var level = player.level();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (var bridge : MillRooms.BRIDGES) {
                require(level.getBlockState(bridge).getCollisionShape(level, bridge).isEmpty(), "A bridge should begin retracted");
                var lever = MillRooms.bridgeLever(bridge);
                move(player, lever.east());
                click(player, lever, Direction.UP);
                require(Block.isShapeFullBlock(level.getBlockState(bridge).getCollisionShape(level, bridge)),
                        "A powered bridge needs a full walking surface");
            }
            complete(player, bridgeRoom, FIRST);
        });
        walkThroughDoor(context, server, bridgeRoom);

        Room reverseRoom = ROOMS.get(6);
        context.waitFor(client -> client.player.getInventory().getItem(1).is(WalkingLoom.REVERSE_BOBBIN), 40);
        context.takeScreenshot("mill-unwinding");
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            reverseKey(player, reverseRoom, MATCH);
            complete(player, reverseRoom, MATCH);
        });
        walkThroughDoor(context, server, reverseRoom);
        context.waitFor(client -> client.player.getInventory().getItem(1).isEmpty(), 40);

        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            require(!isOpen(player.level(), MillRooms.RELAY_DOOR), "The timed gate opened before the relay");
            require(player.getInventory().getItem(1).isEmpty(), "The finale kit was issued before the timed gate");
            complete(player, MillRooms.RELAY_LOCK, Direction.NORTH, MillRooms.RELAY);
        });
        walkThroughGate(context, server, MillRooms.RELAY_DOOR);
        context.waitFor(client -> client.player.getInventory().getItem(1).is(WalkingLoom.REVERSE_BOBBIN), 40);
        context.waitTicks(125);
        Room finalRoom = ROOMS.getLast();
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            require(!isOpen(player.level(), MillRooms.RELAY_DOOR), "The timed gate failed to close");
            reverseKey(player, finalRoom, MillRooms.FINALE);
            complete(player, finalRoom, MillRooms.FINALE);
        });
        walkThroughDoor(context, server, finalRoom);
    }

    private static void reverseKey(ServerPlayer player, Room room, Route expected) {
        move(player, room.start());
        var level = player.level();
        require(level.getBlockEntity(room.lock().above()) instanceof RouteBannerEntity original
                && expected.reversed().orElseThrow().equals(original.route()), "The puzzle should start with a reversed banner");
        player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 0));
        click(player, room.lock().above(), room.facing());
        require(level.getBlockEntity(room.lock().above()) instanceof RouteBannerEntity banner
                && expected.equals(banner.route()), "The Reverse Bobbin did not flip the route");
    }

    private static void verifyFirstRoomWorkshop(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(game -> {
            var level = game.overworld();
            var tiles = level.getEntitiesOfClass(ItemFrame.class, new AABB(0, FEET, 16, 17, FEET + 3, 50),
                    frame -> frame.getTags().contains(WorkshopGuideMaps.TILE_TAG));
            require(tiles.size() == GUIDE_PANELS * 4 && tiles.stream().allMatch(frame -> frame.getItem().has(DataComponents.MAP_ID)),
                    "The six workshop guides need four filled map tiles each");
            require(level.getBlockEntity(WELCOME_PLAQUE) instanceof WorkshopPlaqueEntity plaque
                            && plaque.lines().getFirst().equals("IONA'S WORKSHOP"),
                    "The welcome plaque needs a saved inscription");
            require(level.getBlockState(PRACTICE_LOOM).is(WalkingLoom.SHUTTLE_LOOM)
                            && level.getBlockState(SPOOL_LOCK.north().below()).is(WalkingLoom.START_TILE)
                            && level.getBlockState(REPAIR_SOCKET).is(WalkingLoom.CAP_SOCKET)
                            && level.isEmptyBlock(REPAIR_SOCKET.above(2)),
                    "The practice stations need the new workshop blocks");
            var player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(player, WELCOME_PLAQUE, Direction.SOUTH);
        });
        captureScreen(context, "IONA'S WORKSHOP", "workshop-brass-plaque");
        server.runCommand("tp @p 4.5 64 46 90 8");
        context.waitFor(client -> client.player.getBlockX() == 4 && client.player.getBlockZ() == 46);
        context.waitTicks(16);
        context.takeScreenshot("workshop-bench-map");

        server.runCommand("tp @p 9.5 64 41.5 -45 5");
        context.waitFor(client -> client.player.getBlockX() == 9 && client.player.getBlockZ() == 41);
        context.runOnClient(client -> client.options.hideGui = true);
        try {
            context.waitTicks(10);
            context.takeScreenshot("workshop-custom-blocks");
        } finally {
            context.runOnClient(client -> client.options.hideGui = false);
        }

        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var level = player.level();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            move(player, FIRST_GATE.south(2));
            click(player, LEVER, Direction.SOUTH);
            require(level.getBlockState(LEVER).getValue(LeverBlock.POWERED), "The practice lever did not switch on");
            require(level.hasNeighborSignal(FIRST_GATE.above()) && !isOpen(level, FIRST_GATE),
                    "The practice gate should stay shut beside the powered lever");

            move(player, PRACTICE_LOOM.west());
            click(player, PRACTICE_LOOM, Direction.WEST);
            require(player.containerMenu instanceof LoomMenu menu && menu.stillValid(player),
                    "The Shuttle Loom should support the regular banner menu");
            player.closeContainer();

            recordAndWeave(player, kit(player, 0), kit(player, 2), PRACTICE_RECORD, PRACTICE_LOOM, FIRST);
            var ordinaryBanner = player.getMainHandItem().copy();
            recordAndWeave(player, kit(player, 1), kit(player, 3), PRACTICE_RECORD, PRACTICE_LOOM, FIRST);
            require(player.getMainHandItem().has(DataComponents.CAN_PLACE_ON), "Iona's Shuttle did not weave an Adventure key");
            player.setItemInHand(InteractionHand.MAIN_HAND, ordinaryBanner);
        });
        context.waitTicks(6);
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            placeKey(player, SPOOL_LOCK, Direction.NORTH, FIRST);
            complete(player, SPOOL_LOCK, Direction.NORTH, FIRST);
            ItemStack journal = journal();
            journal.set(DataComponents.CUSTOM_NAME, Component.literal("Test keeper"));
            player.getInventory().setItem(22, journal);
            player.getInventory().setItem(23, new ItemStack(Items.DIAMOND));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        });
        walkThroughGate(context, server, FIRST_GATE);

        context.waitFor(client -> client.player.getInventory().getItem(1).is(WalkingLoom.SHEARS), 40);
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var inventory = player.getInventory();
            require(inventory.getItem(0).is(WalkingLoom.JOURNAL)
                            && inventory.getItem(0).getHoverName().getString().equals("Test keeper"),
                    "The room reset did not preserve the player's journal");
            require(inventory.getItem(2).is(WalkingLoom.LENS) && inventory.getItem(3).is(WalkingLoom.BANNER_ITEM),
                    "The bound key station did not supply its tools");
            for (int slot = 4; slot < inventory.getContainerSize(); slot++) {
                require(inventory.getItem(slot).isEmpty(), "The room reset left old gear in inventory slot " + slot);
            }
            require(player.getOffhandItem().isEmpty() && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),
                    "The room reset left equipment behind");
            inventory.setItem(20, new ItemStack(Items.STICK));
        });
        context.waitTicks(4);
        server.runOnServer(game -> {
            var inventory = game.getPlayerList().getPlayers().getFirst().getInventory();
            require(inventory.getItem(20).is(Items.STICK), "The kit reset repeated without a room transition");
            inventory.setItem(20, ItemStack.EMPTY);
        });

        useJournal(server);
        context.waitFor(client -> client.screen != null && client.screen.getTitle().getString().equals("Keeper’s Journal"), 40);
        context.runOnClient(client -> {
            require(journalButton(client.screen, "‹").active, "The second practice station did not open its own journal page");
            press(journalButton(client.screen, "Hints"), client.screen);
            require(!journalButton(client.screen, "Reveal hint 1").active, "The second practice station inherited the first timer");
        });
        context.takeScreenshot("workshop-second-station-journal");
        context.waitFor(client -> RoomHints.seconds(client.player, ROOMS.getFirst().latch(), 2) > 0, 60);
        context.runOnClient(client -> client.screen.onClose());

        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            require(player.level().getBlockState(FIRST_GATE.west()).getValue(ShuttleSealBlock.SEALED),
                    "The first practice Shuttle Seal did not light");
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 1));
            click(player, BOUND, Direction.NORTH);
        });
        captureScreen(context, "Tension Lens", "workshop-practice-rejected");
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var level = player.level();
            complete(player, BOUND, Direction.NORTH, PRACTICE_WRONG);
            require(!level.getBlockState(BOUND).getValue(RouteLockBlock.POWERED) && !isOpen(level, SECOND_GATE),
                    "The red practice key should not open the bound gate");
            move(player, BOUND.north());
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 0));
            require(player.gameMode.destroyBlock(BOUND.above()), "The practice shears could not remove the red key");
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 2));
            placeKey(player, BOUND, Direction.NORTH, PRACTICE_MATCH);
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 1));
            click(player, BOUND, Direction.NORTH);
        });
        captureScreen(context, "Tension Lens", "workshop-practice-accepted");
        server.runOnServer(game ->
                complete(game.getPlayerList().getPlayers().getFirst(), BOUND, Direction.NORTH, PRACTICE_MATCH));
        walkThroughGate(context, server, SECOND_GATE);
        context.waitFor(client -> client.player.getInventory().getItem(1).is(Items.SMOOTH_SANDSTONE), 40);

        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var level = player.level();
            move(player, REPAIR_SOCKET.above().east());
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 0));
            click(player, REPAIR_SOCKET, Direction.UP);
            require(level.getBlockState(REPAIR_SOCKET.above()).is(Blocks.SMOOTH_SANDSTONE), "The practice cap could not be placed");
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 1));
            require(player.gameMode.destroyBlock(REPAIR_SOCKET.above()), "The practice chisel could not recover the cap");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(REPAIR_SOCKET.above()).inflate(2),
                    item -> item.getItem().is(Items.SMOOTH_SANDSTONE));
            require(!drops.isEmpty(), "The practice cap did not drop");
            var drop = drops.getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, drop.getItem().copy());
            drop.discard();
        });
        context.waitTicks(6);
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            click(player, REPAIR_SOCKET, Direction.UP);
            require(player.level().getBlockState(REPAIR_SOCKET.above()).is(Blocks.SMOOTH_SANDSTONE),
                    "An Adventure player could not reuse the recovered practice cap");
        });
    }

    private static void verifyTimedHints(ClientGameTestContext context, TestServerContext server) {
        useJournal(server);
        context.waitFor(client -> client.screen != null && client.screen.getTitle().getString().equals("Keeper’s Journal"), 40);
        context.runOnClient(client -> press(journalButton(client.screen, "Hints"), client.screen));
        context.runOnClient(client -> require(!journalButton(client.screen, "Reveal hint 1").active,
                "The first hint opened before any time elapsed"));
        context.takeScreenshot("last-shuttle-hints-locked");

        Room first = ROOMS.getFirst();
        Room second = ROOMS.get(1);
        context.waitFor(client -> RoomHints.seconds(client.player, first.latch(), 1) >= 1, 60);
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            for (int tick = 0; tick < 40; tick++) {
                RoomHints.tick(player.level(), second.latch(), second.number(), null);
            }
            require(RoomHints.seconds(player, second.latch()) == 0, "Room one advanced room two's hint timer");
            require(RoomHints.seconds(player, first.latch()) == 0, "Practice advanced the first main room's hint timer");
        });

        for (int i = 0; i < RoomHints.UNLOCK_SECONDS.size(); i++) {
            int hint = i + 1;
            int unlockTime = RoomHints.UNLOCK_SECONDS.get(i);
            server.runOnServer(game -> {
                var player = game.getPlayerList().getPlayers().getFirst();
                int remaining = unlockTime - RoomHints.seconds(player, first.latch(), 1);
                for (int tick = 0; tick < remaining * 20; tick++) {
                    RoomHints.tick(player.level(), first.latch(), first.number(), null);
                }
                require(RoomHints.seconds(player, first.latch(), 1) == unlockTime, "Hint timer missed its threshold");
            });
            String button = "Reveal hint " + hint;
            context.waitFor(client -> journalButton(client.screen, button).active, 40);
            context.runOnClient(client -> press(journalButton(client.screen, button), client.screen));
            if (hint < RoomHints.UNLOCK_SECONDS.size()) {
                context.runOnClient(client -> require(!journalButton(client.screen, "Reveal hint " + (hint + 1)).active,
                        "A later hint unlocked early"));
            }
        }
        context.takeScreenshot("last-shuttle-hints-revealed");
        context.runOnClient(client -> client.screen.onClose());
    }

    private static Button journalButton(Screen screen, String message) {
        return screen.children().stream().filter(child -> child instanceof Button button
                        && button.getMessage().getString().equals(message))
                .map(Button.class::cast).findFirst().orElseThrow();
    }

    private static void press(Button button, Screen screen) {
        screen.setFocused(button);
        require(button.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)), "The journal button could not be pressed");
    }

    private static void useJournal(TestServerContext server) {
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            var journal = journal();
            player.setItemInHand(InteractionHand.MAIN_HAND, journal);
            player.gameMode.useItem(player, player.level(), journal, InteractionHand.MAIN_HAND);
        });
    }

    private static void openJournal(ClientGameTestContext context, TestServerContext server, String screenshot) {
        useJournal(server);
        captureScreen(context, "Keeper’s Journal", screenshot);
    }

    private static void inspectLock(ClientGameTestContext context, TestServerContext server, Room room, String screenshot) {
        server.runOnServer(game -> {
            var player = game.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, kit(player, 3));
            click(player, room.lock(), room.facing());
        });
        captureScreen(context, "Tension Lens", screenshot);
    }

    private static void captureScreen(ClientGameTestContext context, String title, String screenshot) {
        context.waitFor(client -> client.screen != null && client.screen.getTitle().getString().equals(title), 40);
        context.takeScreenshot(screenshot);
        context.runOnClient(client -> client.screen.onClose());
    }

    private static void recordAndWeave(ServerPlayer player, ItemStack spool, ItemStack blankBanner,
                                       BlockPos start, BlockPos loom, Route route) {
        var level = player.level();
        player.setItemInHand(InteractionHand.MAIN_HAND, spool);
        move(player, start);
        player.gameMode.useItem(player, level, spool, InteractionHand.MAIN_HAND);
        walk(player, start, route, 0);
        player.gameMode.useItem(player, level, spool, InteractionHand.MAIN_HAND);
        require(route.equals(spool.get(WalkingLoom.ROUTE)), "The recording track did not produce the bench route");
        move(player, loom.west());
        player.setItemInHand(InteractionHand.OFF_HAND, blankBanner);
        player.setShiftKeyDown(true);
        click(player, loom, Direction.WEST);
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
        placeKey(player, room.lock(), room.facing(), expected);
    }

    private static void placeKey(ServerPlayer player, BlockPos lock, Direction facing, Route expected) {
        move(player, lock.relative(facing));
        player.setShiftKeyDown(true);
        click(player, lock, Direction.UP);
        player.setShiftKeyDown(false);
        require(player.level().getBlockEntity(lock.above()) instanceof RouteBannerEntity banner
                && expected.equals(banner.route()), "Could not place a key at " + lock);
    }

    private static void complete(ServerPlayer player, Room room, Route route) {
        complete(player, room.lock(), room.facing(), route);
    }

    private static void complete(ServerPlayer player, BlockPos lock, Direction facing, Route route) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos start = lock.relative(facing);
        move(player, start);
        click(player, lock, facing);
        walk(player, start, route, RouteLockBlock.clockwiseTurns(facing));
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

    private static ItemStack supplies(ServerPlayer player, boolean legacy, BlockPos barrel, int slot) {
        return legacy ? ((BarrelBlockEntity) player.level().getBlockEntity(barrel)).getItem(slot).copy() : kit(player, slot);
    }

    private static ItemStack kit(ServerPlayer player, int slot) {
        return player.getInventory().getItem(slot + 1).copy();
    }

    private static void walkThroughDoor(ClientGameTestContext context, TestServerContext server, Room room) {
        walkThroughGate(context, server, room.door());
    }

    private static void walkThroughGate(ClientGameTestContext context, TestServerContext server, BlockPos door) {
        context.waitFor(client -> isOpen(client.level, door), 30);
        server.runCommand("tp @p " + (door.getX() + 0.5) + " " + door.getY() + " " + (door.getZ() + 1.5) + " 180 0");
        context.waitFor(client -> client.player.getBlockZ() == door.getZ() + 1);
        context.getInput().holdKey(options -> options.keyUp);
        try {
            context.waitFor(client -> client.player.getBlockZ() < door.getZ(), 50);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
        context.waitTicks(2);
    }

    private static boolean isOpen(net.minecraft.world.level.Level level, Room room) {
        return isOpen(level, room.door());
    }

    private static boolean isOpen(net.minecraft.world.level.Level level, BlockPos door) {
        var state = level.getBlockState(door);
        return (state.is(Blocks.IRON_DOOR) || state.is(WalkingLoom.ROUTE_DOOR)) && state.getValue(DoorBlock.OPEN)
                && level.getBlockState(door.above()).getValue(DoorBlock.OPEN);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }
}

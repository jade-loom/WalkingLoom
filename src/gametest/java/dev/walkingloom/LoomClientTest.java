package dev.walkingloom;

import dev.walkingloom.client.RouteViewerScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class LoomClientTest implements FabricClientGameTest {
    private static final boolean WATCH = Boolean.getBoolean("walkingloom.test.watch");
    private static final BlockPos RECORD_AT = new BlockPos(0, 101, 0);
    private static final BlockPos LOOM = new BlockPos(5, 101, 0);
    private static final BlockPos LOCK = new BlockPos(10, 101, 0);
    private static final BlockPos DOOR = LOCK.west(2);
    private static final BlockPos START = LOCK.north();
    private static final Route RAISED = Route.of(List.of(
            new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 1, -1), new Route.Cell(2, 1, -2)));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (Boolean.getBoolean("walkingloom.test.resumePlayerReplay")) {
            context.runOnClient(client -> client.createWorldOpenFlows().openWorld("The Last Shuttle - Walking Loom", () -> {}));
            context.waitFor(client -> client.player != null && client.level != null && client.player.onGround(), 250);
            try {
                new WorkshopPlayerPlaytest(context).resumeAtEastGate();
            } finally {
                context.runOnClient(client -> client.disconnectWithSavingScreen());
                context.waitFor(client -> client.getSingleplayerServer() == null, 100);
            }
            return;
        }
        if (Boolean.getBoolean("walkingloom.test.createEscapeRooms")) {
            EscapeRooms.create(context, Boolean.getBoolean("walkingloom.test.legacyEscapeRooms"));
            return;
        }
        if (Boolean.getBoolean("walkingloom.test.createLockTestWorld")) {
            LockTestWorld.create(context);
            return;
        }
        TestWorldSave save;
        try (var world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            TestServerContext server = world.getServer();
            context.getInput().resizeWindow(1024, 640);
            server.runCommand("fill -5 100 -8 19 100 5 minecraft:smooth_stone");
            server.runCommand("fill -5 101 -8 19 105 5 air");
            server.runCommand("setblock 5 101 0 minecraft:loom");
            server.runCommand("setblock 10 101 0 walkingloom:route_lock[facing=north]");
            server.runCommand("setblock 9 101 0 minecraft:redstone_wire");
            server.runCommand("setblock 8 101 0 minecraft:iron_door[facing=west,half=lower]");
            server.runCommand("setblock 8 102 0 minecraft:iron_door[facing=west,half=upper]");
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            buildLedge(server, RECORD_AT);
            position(context, server, RECORD_AT, 0, -70);
            server.runOnServer(game -> {
                var player = game.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(0, new ItemStack(WalkingLoom.SPOOL));
                player.getInventory().setItem(1, new ItemStack(WalkingLoom.LOCK_ITEM));
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RED_BANNER));
            });
            context.waitFor(client -> client.player.getMainHandItem().is(WalkingLoom.SPOOL));
            if (WATCH) {
                look(context, -65, 16);
                narrate(context, "Recording an L with a one-block climb", 140);
                look(context, 0, -70);
            }
            useSpool(context);
            context.waitFor(client -> client.player.getMainHandItem().has(WalkingLoom.RECORDING));
            walk(context, RECORD_AT, true);
            require(context.computeOnClient(client -> client.player.getMainHandItem().has(WalkingLoom.RECORDING)),
                    "The recording ended before the last click");
            look(context, 180, -70);
            useSpool(context);
            context.waitFor(client -> !client.player.getMainHandItem().has(WalkingLoom.RECORDING));
            Route recorded = context.computeOnClient(client -> client.player.getMainHandItem().get(WalkingLoom.ROUTE));
            require(RAISED.equals(recorded), "Recorded route differs: " + (recorded == null ? "empty" : recorded.positions()));

            position(context, server, LOOM.west(), -90, 30);
            narrate(context, "Sneak-use the loom to weave the route", 100);
            context.getInput().holdKey(options -> options.keyShift);
            try {
                context.waitTicks(2);
                click(context, LOOM, Direction.WEST);
                context.waitFor(client -> client.player.getOffhandItem().isEmpty());
            } finally {
                context.getInput().releaseKey(options -> options.keyShift);
            }
            server.runOnServer(game -> {
                var player = game.getPlayerList().getPlayers().getFirst();
                var inventory = player.getInventory();
                for (int i = 0; i < inventory.getContainerSize(); i++) {
                    ItemStack stack = inventory.getItem(i);
                    if (stack.is(WalkingLoom.BANNER_ITEM)) {
                        require(stack.get(DataComponents.BASE_COLOR) == DyeColor.RED, "Weaving lost the red dye");
                        inventory.setItem(i, ItemStack.EMPTY);
                        inventory.setItem(2, stack);
                        return;
                    }
                }
                throw new AssertionError("Weaving produced no banner");
            });
            position(context, server, START, 0, 40);
            context.getInput().pressKey(options -> options.keyHotbarSlots[2]);
            context.waitFor(client -> client.player.getMainHandItem().is(WalkingLoom.BANNER_ITEM));
            context.getInput().holdKey(options -> options.keyShift);
            try {
                context.waitTicks(2);
                click(context, LOCK, Direction.UP);
                context.waitFor(client -> client.level.getBlockEntity(LOCK.above()) instanceof RouteBannerEntity banner
                        && RAISED.equals(banner.route()) && banner.color() == DyeColor.RED);
            } finally {
                context.getInput().releaseKey(options -> options.keyShift);
            }
            context.waitTicks(2);
            click(context, LOCK.above(), Direction.NORTH);
            context.waitForScreen(RouteViewerScreen.class);
            context.clickScreenButton("viewer.walkingloom.pause");
            context.clickScreenButton("viewer.walkingloom.next");
            context.clickScreenButton("viewer.walkingloom.next");
            context.clickScreenButton("viewer.walkingloom.next");
            context.takeScreenshot("route-viewer");
            if (WATCH) {
                context.waitTicks(140);
            }
            context.clickScreenButton("viewer.walkingloom.close");
            context.waitForScreen(null);

            server.runCommand("setblock 10 101 0 walkingloom:route_lock[facing=east]");
            context.waitFor(client -> client.level.getBlockState(LOCK).getValue(RouteLockBlock.FACING) == Direction.EAST);
            click(context, LOCK.above(), Direction.NORTH);
            context.waitForScreen(RouteViewerScreen.class);
            context.waitTicks(55);
            context.takeScreenshot("route-viewer-rotated");
            context.clickScreenButton("viewer.walkingloom.replay");
            context.clickScreenButton("viewer.walkingloom.pause");
            context.clickScreenButton("viewer.walkingloom.next");
            context.clickScreenButton("viewer.walkingloom.previous");
            context.clickScreenButton("viewer.walkingloom.close");
            context.waitForScreen(null);
            server.runCommand("setblock 10 101 0 walkingloom:route_lock[facing=north]");
            context.waitFor(client -> client.level.getBlockState(LOCK).getValue(RouteLockBlock.FACING) == Direction.NORTH);

            narrate(context, "First attempt on flat ground", 100);
            click(context, LOCK, Direction.NORTH);
            walk(context, START, false);
            context.waitTicks(2);
            require(!powered(server), "Flat walk unlocked the raised route");
            require(!doorOpen(server), "The door opened during the flat attempt");
            narrate(context, "The flat route failed. The iron door stayed shut.", 100);
            buildLedge(server, START);
            position(context, server, START, 0, 35);
            narrate(context, "Second attempt with the one-block ledge", 100);
            click(context, LOCK, Direction.NORTH);
            walk(context, START, true);
            context.waitFor(client -> client.level.getBlockState(LOCK).getValue(RouteLockBlock.POWERED), 25);
            require(doorOpen(server), "The lock powered but the iron door stayed shut");
            showcase(context, server);
            context.takeScreenshot("route-banner-powered-lock");
            require(powered(server), "Correct walk did not leave the lock powered for the expected window");
            narrate(context, "The ledge worked. Reopening the save to check persistence.", 0);
        }

        try (var world = save.open()) {
            TestServerContext server = world.getServer();
            context.waitFor(client -> client.level.getBlockEntity(LOCK.above()) instanceof RouteBannerEntity banner
                    && RAISED.equals(banner.route()) && banner.color() == DyeColor.RED);
            context.waitFor(client -> !client.level.getBlockState(LOCK).getValue(RouteLockBlock.POWERED), 80);
            context.waitTicks(12);
            require(!doorOpen(server), "The iron door stayed open after the pulse expired");
            context.takeScreenshot("route-banner-idle-lock");
            narrate(context, "The banner survived reload and the pulse ended", 100);
            position(context, server, START, 0, 35);
            click(context, LOCK, Direction.NORTH);
            walk(context, START, true);
            context.waitFor(client -> client.level.getBlockState(LOCK).getValue(RouteLockBlock.POWERED), 25);
            require(doorOpen(server), "The iron door did not open after reload");
            if (WATCH) {
                showcase(context, server);
                narrate(context, "Checks passed. The same route opened the door after reload.", 220);
            }
            checkWorldPreview(context, server);
            checkBoundLock(context, server);
        }
    }

    private static void checkBoundLock(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("setblock 10 101 0 walkingloom:bound_route_lock[facing=north]");
        context.waitFor(client -> client.level.getBlockState(LOCK).is(WalkingLoom.BOUND_LOCK));
        position(context, server, START, 0, 35);
        context.getInput().holdKey(options -> options.keyShift);
        try {
            context.waitTicks(2);
            click(context, LOCK, Direction.NORTH);
            context.waitTicks(5);
        } finally {
            context.getInput().releaseKey(options -> options.keyShift);
        }
        require(server.computeOnServer(game -> game.overworld().getBlockEntity(LOCK) instanceof RouteLockEntity lock
                && RAISED.equals(lock.boundRoute())), "Sneak-click did not pair the bound lock");
        context.waitTicks(2);
        click(context, LOCK.above(), Direction.NORTH);
        context.waitForScreen(RouteViewerScreen.class);
        context.clickScreenButton("viewer.walkingloom.close");
        context.waitForScreen(null);
        click(context, LOCK, Direction.NORTH);
        walk(context, START, true);
        context.waitFor(client -> client.level.getBlockState(LOCK).getValue(RouteLockBlock.POWERED), 25);
        require(doorOpen(server), "The paired lock did not open the wired door");
        showcase(context, server);
        context.takeScreenshot("bound-route-lock");

        context.waitFor(client -> !client.level.getBlockState(LOCK).getValue(RouteLockBlock.POWERED), 70);
        server.runOnServer(game -> ((RouteLockEntity) game.overworld().getBlockEntity(LOCK)).bind(EscapeRooms.FIRST));
        long opened = previewFromMap(context, server, 10);
        long visible = countGreenPixels(context.takeScreenshot("mismatched-route-preview"));
        context.waitFor(client -> client.level.getGameTime() >= opened + 105, 120);
        long expired = countGreenPixels(context.takeScreenshot("mismatched-route-expired"));
        require(visible > expired + 100, "The mismatched banner did not highlight its raised route");
        position(context, server, START, 0, 35);
        click(context, LOCK, Direction.NORTH);
        walk(context, START, true);
        require(!powered(server) && !doorOpen(server), "The mismatched banner opened the door");
    }

    private static void checkWorldPreview(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("fill 13 101 0 13 103 0 minecraft:smooth_stone");
        long opened = previewFromMap(context, server, 55);
        long highlighted = countGreenPixels(context.takeScreenshot("world-route-preview"));
        context.waitFor(client -> client.level.getGameTime() >= opened + 105, 80);
        long expired = countGreenPixels(context.takeScreenshot("world-route-expired"));
        require(highlighted > expired + 100, "The green ledge tile was missing or stayed lit past 100 ticks from opening");

        previewFromMap(context, server, 105);
        long afterWaitingInMap = countGreenPixels(context.takeScreenshot("world-route-expired-in-map"));
        require(afterWaitingInMap <= expired + 100, "Closing the map restarted the expired preview");
    }

    private static long previewFromMap(ClientGameTestContext context, TestServerContext server, int mapTicks) {
        position(context, server, START, 0, 35);
        click(context, LOCK.above(), Direction.NORTH);
        context.waitForScreen(RouteViewerScreen.class);
        long opened = context.computeOnClient(client -> client.level.getGameTime());
        context.waitTicks(mapTicks);
        context.clickScreenButton("viewer.walkingloom.close");
        context.waitForScreen(null);
        position(context, server, new BlockPos(13, 104, 0), 135, 55);
        context.waitTicks(8);
        return opened;
    }

    private static long countGreenPixels(Path screenshot) {
        try {
            var image = ImageIO.read(screenshot.toFile());
            long pixels = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int color = image.getRGB(x, y);
                    int red = color >> 16 & 255;
                    int green = color >> 8 & 255;
                    int blue = color & 255;
                    if (green > red + 30 && green > blue + 18) {
                        pixels++;
                    }
                }
            }
            return pixels;
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private static void showcase(ClientGameTestContext context, TestServerContext server) {
        position(context, server, START.north(2).west(), -7.0F, 4);
    }

    private static void narrate(ClientGameTestContext context, String message, int ticks) {
        if (WATCH) {
            context.runOnClient(client -> client.gui.getChat().addMessage(Component.literal(message)));
            if (ticks > 0) {
                context.waitTicks(ticks);
            }
        }
    }

    private static void buildLedge(TestServerContext server, BlockPos origin) {
        server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_stone".formatted(
                origin.getX() + 2, origin.getY(), origin.getZ() - 2,
                origin.getX() + 2, origin.getY(), origin.getZ() - 1));
    }

    private static void walk(ClientGameTestContext context, BlockPos origin, boolean raised) {
        walkTo(context, origin.east(2), -90, false);
        BlockPos firstNorth = origin.east(2).north();
        walkTo(context, raised ? firstNorth.above() : firstNorth, 180, raised);
        BlockPos finalNorth = firstNorth.north();
        walkTo(context, raised ? finalNorth.above() : finalNorth, 180, false);
    }

    private static void walkTo(ClientGameTestContext context, BlockPos destination, float yaw, boolean jump) {
        look(context, yaw, 0);
        if (jump) {
            context.getInput().holdKey(options -> options.keyJump);
        }
        context.getInput().holdKey(options -> options.keyUp);
        try {
            context.waitFor(client -> client.player.getBlockX() == destination.getX()
                    && client.player.getBlockZ() == destination.getZ(), 35);
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
            if (jump) {
                context.getInput().releaseKey(options -> options.keyJump);
            }
        }
        context.waitFor(client -> client.player.onGround() && client.player.blockPosition().equals(destination), 35);
        context.waitTicks(3);
    }

    private static void useSpool(ClientGameTestContext context) {
        context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
    }

    private static void click(ClientGameTestContext context, BlockPos pos, Direction face) {
        Vec3 hit = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, face, pos, false)));
    }

    private static void position(ClientGameTestContext context, TestServerContext server, BlockPos pos, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f %.1f %.1f",
                pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, pitch));
        context.waitFor(client -> client.player.blockPosition().equals(pos) && client.player.onGround());
        context.waitTicks(2);
    }

    private static void look(ClientGameTestContext context, float yaw, float pitch) {
        context.runOnClient(client -> {
            client.player.setYRot(yaw);
            client.player.setXRot(pitch);
        });
        context.waitTick();
    }

    private static boolean powered(TestServerContext server) {
        return server.computeOnServer(game -> game.overworld().getBlockState(LOCK).getValue(RouteLockBlock.POWERED));
    }

    private static boolean doorOpen(TestServerContext server) {
        return server.computeOnServer(game -> game.overworld().getBlockState(DOOR).getValue(DoorBlock.OPEN));
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}

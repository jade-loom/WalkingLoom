package dev.walkingloom;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.advancements.criterion.BlockPredicate;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

final class EscapeRooms {
    private static final String WORLD_NAME = "The Last Shuttle - Walking Loom";
    private static final String PACK = "walking_loom_escape";
    static final int FEET = 64;

    static final List<Room> ROOMS = List.of(
            new Room(1, "The First Thread", 0, 5, Direction.NORTH,
                    Blocks.POLISHED_ANDESITE, Blocks.WAXED_CUT_COPPER, Blocks.OCHRE_FROGLIGHT),
            new Room(2, "High Stitch", -16, 5, Direction.NORTH,
                    Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.VERDANT_FROGLIGHT),
            new Room(3, "Iona's Bench", -32, 4, Direction.NORTH,
                    Blocks.STRIPPED_SPRUCE_WOOD, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.SHROOMLIGHT),
            new Room(4, "Tension Gallery", -48, 4, Direction.NORTH,
                    Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.AMETHYST_BLOCK, Blocks.PEARLESCENT_FROGLIGHT),
            new Room(5, "The East Gate", -64, 4, Direction.EAST,
                    Blocks.DEEPSLATE_TILES, Blocks.GILDED_BLACKSTONE, Blocks.OCHRE_FROGLIGHT),
            new Room(6, "The Tension Bridge", -80, 5, Direction.NORTH, Blocks.STONE, Blocks.STONE, Blocks.OCHRE_FROGLIGHT),
            new Room(7, "The Unwinding", -96, 5, Direction.NORTH, Blocks.STONE, Blocks.STONE, Blocks.OCHRE_FROGLIGHT),
            new Room(8, "The Shuttle Relay", -112, 4, Direction.NORTH, Blocks.STONE, Blocks.STONE, Blocks.OCHRE_FROGLIGHT));

    private static List<Room> rooms(boolean legacy) {
        return legacy ? ROOMS.subList(0, 5) : ROOMS;
    }

    static final Route FIRST = route(step(1, 0), step(2, 0), step(2, -1), step(2, -2));
    static final Route HIGH = route(step(1, 0), step(2, 0), new Route.Cell(2, 1, -1),
            new Route.Cell(2, 1, -2), new Route.Cell(1, 1, -2));
    static final Route WEAVE = route(step(1, 0), step(2, 0), step(2, -1), step(3, -1), step(3, -2));
    static final Route REFERENCE = route(step(1, 0), step(2, 0), step(2, -1), step(2, -2), step(1, -2));
    static final Route MATCH = route(step(1, 0), step(2, 0), step(2, -1), step(2, -2), step(3, -2));
    static final Route REJECT = route(step(1, 0), step(2, 0), step(2, -1), step(3, -1), step(4, -1));
    static final Route EAST = route(step(0, -1), new Route.Cell(0, 1, -2), new Route.Cell(1, 1, -2),
            step(2, -2), step(2, -3), step(1, -3), step(0, -3), step(0, -4));
    static final Route EAST_REFERENCE = route(step(0, -1), new Route.Cell(0, 1, -2), new Route.Cell(1, 1, -2),
            step(2, -2), step(2, -3), step(1, -3), step(0, -3), step(-1, -3));

    static final BlockPos RECORD_START = new BlockPos(10, FEET, -21);
    static final BlockPos LOOM = new BlockPos(14, FEET, -20);
    static final BlockPos WEAVE_BARREL = new BlockPos(13, FEET, -19);
    static final BlockPos MATCH_BARREL = new BlockPos(12, FEET, -36);
    static final BlockPos REFERENCE_DISPLAY = new BlockPos(10, FEET, -44);
    static final BlockPos EAST_BARREL = new BlockPos(12, FEET, -51);
    static final BlockPos FIRST_SOCKET = new BlockPos(7, FEET - 1, -53);
    static final BlockPos SECOND_SOCKET = new BlockPos(7, FEET - 1, -52);

    private EscapeRooms() {}

    static void create(ClientGameTestContext context, boolean legacy) {
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            settings.setName(legacy ? "The Last Shuttle - Classic" : WORLD_NAME);
            settings.setAllowCommands(false);
        }).create()) {
            var server = world.getServer();
            BlockPos start = legacy ? new BlockPos(8, FEET, 14) : FirstRoomWorkshop.SPAWN;
            String returnToStart = "tp @p " + (start.getX() + 0.5) + " " + start.getY()
                    + " " + (start.getZ() + 0.5) + " 180 2";
            context.getInput().resizeWindow(1280, 720);
            writeProgression(world.getWorldSave().getSaveDirectory().resolve("datapacks").resolve(PACK), legacy);
            server.runOnServer(game -> {
                game.getPackRepository().reload();
                build(game.overworld(), legacy);
                if (!legacy) {
                    game.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, journal());
                }
            });
            server.runCommand("datapack enable \"file/" + PACK + "\"");
            server.runCommand("difficulty peaceful");
            server.runCommand("defaultgamemode adventure");
            server.runCommand("gamemode adventure @p");
            server.runCommand("setworldspawn " + coordinates(start));
            server.runCommand("spawnpoint @p " + coordinates(start));
            server.runCommand(returnToStart);
            context.waitFor(client -> client.player.blockPosition().equals(start));
            context.waitTicks(20);
            if (!server.computeOnServer(game -> game.getFunctions().get(Identifier.parse(PACK + ":tick")).isPresent())) {
                throw new IllegalStateException("The workshop supply pack did not load");
            }
            context.takeScreenshot("escape-room-1");

            if (Boolean.getBoolean("walkingloom.test.playerReplay")) {
                new WorkshopPlayerPlaytest(context).play();
            } else {
                EscapeRoomPlaytest.verify(context, server, legacy);
            }
            context.waitTicks(95);
            server.runOnServer(game -> {
                for (Room room : rooms(legacy)) {
                    if (!game.overworld().getBlockState(room.door()).getValue(DoorBlock.OPEN)) {
                        throw new IllegalStateException("The workshop gate in room " + room.number + " did not stay open");
                    }
                }
                resetPuzzles(game.overworld(), legacy);
                if (!legacy) {
                    FirstRoomWorkshop.reset(game.overworld());
                }
                var player = game.getPlayerList().getPlayers().getFirst();
                player.removeAttached(WalkingLoom.ACTIVE_ROOM_LOADOUT);
                player.removeAttached(WalkingLoom.ROOM_HINT_SECONDS);
                player.removeAttached(WalkingLoom.ROOM_HINT_PARTIAL_SECONDS);
                var inventory = player.getInventory();
                inventory.clearContent();
                if (!legacy) {
                    inventory.setItem(0, journal());
                }
            });
            server.runCommand(returnToStart);
            context.waitFor(client -> client.player.blockPosition().equals(start)
                    && (legacy ? client.player.getInventory().getItem(0).isEmpty()
                    : client.player.getInventory().getItem(0).is(WalkingLoom.JOURNAL)));
            context.waitTicks(5);
        }
    }

    private static void build(ServerLevel level, boolean legacy) {
        int end = legacy ? -73 : -121;
        fill(level, new BlockPos(0, FEET - 1, end), new BlockPos(16, FEET - 1, 16), legacy ? Blocks.POLISHED_DEEPSLATE : WalkingLoom.SHUTTLE_PARQUET);
        fill(level, new BlockPos(0, FEET + 6, end), new BlockPos(16, FEET + 6, 16), legacy ? Blocks.DEEPSLATE_TILES : WalkingLoom.LOOM_RIB);
        fill(level, new BlockPos(0, FEET, 16), new BlockPos(16, FEET + 5, 16), legacy ? Blocks.POLISHED_ANDESITE : WalkingLoom.WARP_BOARD);

        for (Room room : rooms(legacy)) {
            buildRoom(level, room, legacy);
        }
        for (int wall : List.of(0, 16)) {
            fill(level, new BlockPos(wall, FEET, end), new BlockPos(wall, FEET + 5, end + 8), legacy ? Blocks.POLISHED_BLACKSTONE_BRICKS : WalkingLoom.MADDER_PLASTER);
        }
        fill(level, new BlockPos(0, FEET, end), new BlockPos(16, FEET + 5, end), legacy ? Blocks.POLISHED_BLACKSTONE_BRICKS : WalkingLoom.LINEN_PLASTER);
        fill(level, new BlockPos(5, FEET - 1, end + 1), new BlockPos(11, FEET - 1, end + 7), legacy ? Blocks.GOLD_BLOCK : WalkingLoom.DYE_TILE);
        fill(level, new BlockPos(5, FEET + 6, end + 2), new BlockPos(11, FEET + 6, end + 7),
                legacy ? Blocks.OCHRE_FROGLIGHT : WalkingLoom.BOBBIN_LAMP);
        landingCrest(level, end, legacy);
        label(level, legacy, new BlockPos(8, FEET, end + 3), "KEEPER'S LANDING", "The last shuttle", "is home.");
        level.setBlockAndUpdate(new BlockPos(8, FEET, 10), Blocks.WAXED_CHISELED_COPPER.defaultBlockState());
        label(level, legacy, new BlockPos(8, FEET + 1, 10), "THE LAST SHUTTLE", "Iona's workshop",
                legacy ? "5 escape rooms" : "Use your journal");
        markTrack(level, ROOMS.getFirst().start(), FIRST,
                legacy ? Blocks.CYAN_CONCRETE : WalkingLoom.START_TILE, Blocks.YELLOW_TERRACOTTA);
        label(level, legacy, new BlockPos(5, FEET, 13), "Stand on cyan", "Right-click the lock", "Walk the gold tiles");
        for (Route.Cell cell : HIGH.positions()) {
            if (cell.y() > 0) {
                level.setBlockAndUpdate(at(ROOMS.get(1).start(), cell).below(), Blocks.PRISMARINE_BRICKS.defaultBlockState());
            }
        }
        label(level, legacy, new BlockPos(7, FEET, -3), "Read the banner", "Green means jump", "Stand on cyan", "Click the lock");

        level.setBlockAndUpdate(LOOM, legacy ? Blocks.LOOM.defaultBlockState()
                : WalkingLoom.SHUTTLE_LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        markTrack(level, RECORD_START, WEAVE, Blocks.GOLD_BLOCK, Blocks.ORANGE_CONCRETE);
        label(level, legacy, new BlockPos(9, FEET, -19), "Start on gold", "Use the shuttle", "Walk orange", "Use it again");
        label(level, legacy, new BlockPos(14, FEET, -22), "Shuttle in hand", "Banner in offhand", "Sneak-use the loom");
        label(level, legacy, new BlockPos(6, FEET, -19), "Sneak-place key", "on top of lock", "Stand on cyan", "Click the lock");
        label(level, legacy, new BlockPos(14, FEET, -18), "Wrong route?", "Sneak-use spool", "to clear it.");
        if (!legacy) {
            hangLamp(level, new BlockPos(13, FEET + 3, -20));
            level.setBlockAndUpdate(new BlockPos(14, FEET, -24), WalkingLoom.YARN_RACK.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(11, FEET, -18), WalkingLoom.YARN_RACK.defaultBlockState());
        }

        display(level, legacy, REFERENCE_DISPLAY, REFERENCE, DyeColor.PURPLE, "REFERENCE", "1 move may differ");
        display(level, legacy, REFERENCE_DISPLAY.west(3), MATCH, DyeColor.LIGHT_BLUE, "CANDIDATE A", "Read its route.");
        display(level, legacy, REFERENCE_DISPLAY.east(3), REJECT, DyeColor.YELLOW, "CANDIDATE B", "Read its route.");
        label(level, legacy, new BlockPos(8, FEET, -36), "Compare routes", "Only one fits", "Shear red key",
                legacy ? "Check the barrel" : "Check your hotbar");
        label(level, legacy, new BlockPos(6, FEET, -41), "Sneak-place key", "Stand on cyan", "Click the lock", "Walk key route");
        if (!legacy) {
            plaque(level, new BlockPos(12, FEET, -36), "TENSION LENS", "Use on the lock", "to read the key");
        }

        for (BlockPos socket : List.of(FIRST_SOCKET, SECOND_SOCKET)) {
            level.setBlockAndUpdate(socket, (legacy ? Blocks.GOLD_BLOCK : WalkingLoom.CAP_SOCKET).defaultBlockState());
        }
        label(level, legacy, new BlockPos(10, FEET, -52), "East-facing lock", "Read its banner", "Cap the gold sockets", "Start on cyan");

        resetPuzzles(level, legacy);
        if (!legacy) {
            FirstRoomWorkshop.build(level);
            MillRooms.build(level);
        }
    }

    private static void landingCrest(ServerLevel level, int end, boolean legacy) {
        List<String> rows = List.of(
                "....G....",
                "...GTG...",
                "..GTTTG..",
                ".GTWLWTG.",
                "..GTTTG..",
                "...GTG...",
                "....G....");
        for (int row = 0; row < rows.size(); row++) {
            for (int column = 0; column < rows.get(row).length(); column++) {
                Block block = switch (rows.get(row).charAt(column)) {
                    case 'G' -> legacy ? Blocks.WAXED_CHISELED_COPPER : WalkingLoom.LOOM_RIB;
                    case 'T' -> legacy ? Blocks.WAXED_OXIDIZED_CUT_COPPER : WalkingLoom.SELVEDGE_WALL;
                    case 'W' -> legacy ? Blocks.WHITE_GLAZED_TERRACOTTA : WalkingLoom.LINEN_PLASTER;
                    case 'L' -> legacy ? Blocks.VERDANT_FROGLIGHT : WalkingLoom.BOBBIN_LAMP;
                    default -> legacy ? Blocks.POLISHED_BLACKSTONE_BRICKS : WalkingLoom.MADDER_PLASTER;
                };
                level.setBlockAndUpdate(new BlockPos(4 + column, FEET + 6 - row, end), block.defaultBlockState());
            }
        }
    }

    private static void buildRoom(ServerLevel level, Room room, boolean legacy) {
        int north = room.exitZ;
        int south = north + 15;
        if (!legacy) {
            MillDecor.room(level, room.number, north);
            int plaqueX = room.number == 8 ? 13 : 11;
            level.setBlockAndUpdate(new BlockPos(plaqueX, FEET, north + 13), WalkingLoom.LOOM_RIB.defaultBlockState());
            plaque(level, new BlockPos(plaqueX, FEET + 1, north + 13), "ROOM " + room.number, room.name);
            return;
        }
        Block wallBlock = room.wall;
        Block trim = room.trim;
        for (int wall : List.of(0, 16)) {
            fill(level, new BlockPos(wall, FEET, north), new BlockPos(wall, FEET + 5, south), wallBlock);
            fill(level, new BlockPos(wall, FEET + 2, north), new BlockPos(wall, FEET + 2, south), trim);
            for (int z = north + 2; z < south; z += 5) {
                int column = wall == 0 ? 1 : 15;
                fill(level, new BlockPos(column, FEET, z), new BlockPos(column, FEET + 5, z), wallBlock);
                level.setBlockAndUpdate(new BlockPos(column, FEET + 3, z), room.light.defaultBlockState());
            }
        }
        fill(level, new BlockPos(1, FEET, north), new BlockPos(15, FEET + 5, north), wallBlock);
        fill(level, new BlockPos(6, FEET, north), new BlockPos(10, FEET + 3, north), trim);
        for (int z = north + 3; z < south; z += 4) {
            fill(level, new BlockPos(6, FEET + 6, z), new BlockPos(10, FEET + 6, z), room.light);
        }
        for (int z = north + 2; z < south; z += 2) {
            for (int x : List.of(2, 14)) {
                level.setBlockAndUpdate(new BlockPos(x, FEET - 1, z), trim.defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(x, FEET - 1, z + 1), wallBlock.defaultBlockState());
            }
        }
        fill(level, new BlockPos(1, FEET - 1, north + 1), new BlockPos(15, FEET - 1, north + 1), trim);

        level.setBlockAndUpdate(new BlockPos(11, FEET, north + 13), trim.defaultBlockState());
        label(level, true, new BlockPos(11, FEET + 1, north + 13), "ROOM " + room.number, room.name);
    }

    private static void resetPuzzles(ServerLevel level, boolean legacy) {
        for (Room room : rooms(legacy)) {
            if (legacy) {
                level.setBlockAndUpdate(room.latch(), room.trim.defaultBlockState());
                level.setBlockAndUpdate(room.indicator(), Blocks.REDSTONE_LAMP.defaultBlockState());
            } else {
                level.setBlockAndUpdate(room.latch(), WalkingLoom.SHUTTLE_SEAL.defaultBlockState());
                ((ShuttleSealEntity) Objects.requireNonNull(level.getBlockEntity(room.latch()))).link(room.lock(), room.number);
            }
            Block doorBlock = legacy ? Blocks.IRON_DOOR : WalkingLoom.ROUTE_DOOR;
            var door = doorBlock.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
            level.setBlockAndUpdate(room.door(), door);
            level.setBlockAndUpdate(room.door().above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            if (!legacy) {
                ((RouteDoorEntity) Objects.requireNonNull(level.getBlockEntity(room.door()))).link(room.lock(), true);
            }
        }
        setupLock(level, ROOMS.get(0), FIRST, DyeColor.ORANGE, null, legacy);
        setupLock(level, ROOMS.get(1), HIGH, DyeColor.CYAN, null, legacy);
        setupLock(level, ROOMS.get(2), null, DyeColor.ORANGE, legacy ? null : WEAVE, legacy);
        setupLock(level, ROOMS.get(3), REJECT, DyeColor.RED, legacy ? null : REFERENCE, legacy);
        setupLock(level, ROOMS.get(4), EAST, DyeColor.BLUE, legacy ? null : EAST_REFERENCE, legacy);

        for (BlockPos socket : List.of(FIRST_SOCKET, SECOND_SOCKET)) {
            level.setBlockAndUpdate(socket.above(), Blocks.AIR.defaultBlockState());
        }
        ItemStack[] weaving = {new ItemStack(legacy ? WalkingLoom.SPOOL : WalkingLoom.WORKSHOP_SPOOL),
                new ItemStack(Items.ORANGE_BANNER, 8), shears(level, legacy)};
        ItemStack[] comparison = {shears(level, legacy), key(level, MATCH, DyeColor.LIGHT_BLUE, "Candidate A", legacy),
                key(level, REJECT, DyeColor.YELLOW, "Candidate B", legacy), legacy ? ItemStack.EMPTY : new ItemStack(WalkingLoom.LENS)};
        ItemStack[] repairs = repairSupplies(level, legacy);
        if (legacy) {
            barrel(level, WEAVE_BARREL, weaving);
            barrel(level, MATCH_BARREL, comparison);
            barrel(level, EAST_BARREL, repairs);
        } else {
            MillRooms.reset(level);
            List<ItemStack> reverseKit = List.of(new ItemStack(WalkingLoom.REVERSE_BOBBIN));
            List<List<ItemStack>> kits = List.of(List.of(), List.of(), List.of(weaving), List.of(comparison),
                    List.of(repairs), List.of(), reverseKit, List.of());
            List<BlockPos> seals = ROOMS.stream().map(Room::latch).toList();
            for (int i = 0; i < kits.size(); i++) {
                var seal = (ShuttleSealEntity) Objects.requireNonNull(level.getBlockEntity(seals.get(i)));
                if (i == kits.size() - 1) {
                    seal.setLoadout(new RoomLoadout(seals, List.of(kits.get(i), reverseKit),
                            Optional.of(MillRooms.RELAY_DOOR.getZ())));
                } else {
                    var roomKits = i == 0 ? FirstRoomWorkshop.practiceKits(level) : List.of(kits.get(i));
                    seal.setLoadout(new RoomLoadout(seals, roomKits));
                }
            }
        }
    }

    static ItemStack[] repairSupplies(ServerLevel level, boolean legacy) {
        ItemStack caps = new ItemStack(Items.SMOOTH_SANDSTONE, 2);
        caps.set(DataComponents.CAN_PLACE_ON, predicate(level, legacy ? Blocks.GOLD_BLOCK : WalkingLoom.CAP_SOCKET));
        caps.set(DataComponents.CUSTOM_NAME, Component.literal("Stone caps · gold sockets"));
        caps.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("guide.walkingloom.stone_cap"))));
        ItemStack chisel = new ItemStack(Items.IRON_PICKAXE);
        chisel.set(DataComponents.CAN_BREAK, predicate(level, Blocks.SMOOTH_SANDSTONE));
        chisel.set(DataComponents.CUSTOM_NAME, Component.literal("Cap chisel"));
        chisel.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("guide.walkingloom.cap_chisel"))));
        return new ItemStack[]{caps, chisel};
    }

    static void setupLock(ServerLevel level, Room room, Route route, DyeColor dye, Route reference, boolean legacy) {
        Block lock = reference == null ? WalkingLoom.LOCK : WalkingLoom.BOUND_LOCK;
        level.setBlockAndUpdate(room.start().below(), (legacy ? Blocks.CYAN_CONCRETE : WalkingLoom.START_TILE).defaultBlockState());
        level.setBlockAndUpdate(room.lock(), lock.defaultBlockState().setValue(RouteLockBlock.FACING, room.facing));
        if (reference != null) {
            ((RouteLockEntity) Objects.requireNonNull(level.getBlockEntity(room.lock()))).bind(reference);
        }
        if (route == null) {
            level.setBlockAndUpdate(room.lock().above(), Blocks.AIR.defaultBlockState());
        } else {
            banner(level, room.lock().above(), route, dye, room.facing);
        }
    }

    static ItemStack key(ServerLevel level, Route route, DyeColor dye, String name, boolean legacy) {
        ItemStack stack = new ItemStack(WalkingLoom.BANNER_ITEM);
        stack.set(DataComponents.BASE_COLOR, dye);
        stack.set(WalkingLoom.ROUTE, route);
        stack.set(DataComponents.CAN_PLACE_ON, predicate(level, legacy ? WalkingLoom.LOCK : WalkingLoom.BOUND_LOCK));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    static ItemStack shears(ServerLevel level, boolean legacy) {
        ItemStack shears = new ItemStack(legacy ? Items.SHEARS : WalkingLoom.SHEARS);
        shears.set(DataComponents.CAN_BREAK, new AdventureModePredicate(List.of(BlockPredicate.Builder.block()
                .of(level.registryAccess().lookupOrThrow(Registries.BLOCK), WalkingLoom.BANNER)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(RouteBannerBlock.FACING, Direction.NORTH))
                .build())));
        return shears;
    }

    static ItemStack journal() {
        ItemStack journal = new ItemStack(WalkingLoom.JOURNAL);
        journal.set(WalkingLoom.JOURNAL_SEALS, ROOMS.stream().map(Room::latch).toList());
        return journal;
    }

    private static AdventureModePredicate predicate(ServerLevel level, Block block) {
        return new AdventureModePredicate(List.of(BlockPredicate.Builder.block()
                .of(level.registryAccess().lookupOrThrow(Registries.BLOCK), block).build()));
    }

    static void banner(ServerLevel level, BlockPos pos, Route route, DyeColor color, Direction facing) {
        var state = WalkingLoom.BANNER.defaultBlockState().setValue(RouteBannerBlock.FACING, facing);
        level.setBlockAndUpdate(pos, state);
        var banner = Objects.requireNonNull(level.getBlockEntity(pos));
        ItemStack item = new ItemStack(WalkingLoom.BANNER_ITEM);
        item.set(WalkingLoom.ROUTE, route);
        item.set(DataComponents.BASE_COLOR, color);
        banner.applyComponentsFromItemStack(item);
        banner.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }

    private static void display(ServerLevel level, boolean legacy, BlockPos pos, Route route,
                                DyeColor color, String title, String hint) {
        level.setBlockAndUpdate(pos, Blocks.AMETHYST_BLOCK.defaultBlockState());
        banner(level, pos.above(), route, color, Direction.SOUTH);
        label(level, legacy, pos.south(), title, hint);
    }

    static void markTrack(ServerLevel level, BlockPos start, Route route, Block origin, Block track) {
        level.setBlockAndUpdate(start.below(), origin.defaultBlockState());
        for (Route.Cell position : route.positions()) {
            level.setBlockAndUpdate(at(start, position).below(), track.defaultBlockState());
        }
    }

    static void barrel(ServerLevel level, BlockPos pos, ItemStack... supplies) {
        level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        var barrel = (BarrelBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
        barrel.clearContent();
        for (int i = 0; i < supplies.length; i++) {
            barrel.setItem(i, supplies[i]);
        }
        barrel.setChanged();
    }

    private static void label(ServerLevel level, boolean legacy, BlockPos pos, String... lines) {
        if (!legacy) {
            plaque(level, pos, lines);
            return;
        }
        level.setBlockAndUpdate(pos, Blocks.SPRUCE_SIGN.defaultBlockState());
        var sign = (SignBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
        sign.updateText(text -> {
            for (int i = 0; i < lines.length; i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            return text.setColor(DyeColor.WHITE).setHasGlowingText(true);
        }, true);
        sign.setWaxed(true);
    }

    static void plaque(ServerLevel level, BlockPos pos, String... lines) {
        level.setBlockAndUpdate(pos, WalkingLoom.BRASS_PLAQUE.defaultBlockState());
        ((WorkshopPlaqueEntity) Objects.requireNonNull(level.getBlockEntity(pos))).inscribe(List.of(lines));
    }

    static void hangLamp(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, WalkingLoom.BOBBIN_LAMP.defaultBlockState());
        fill(level, pos.above(), new BlockPos(pos.getX(), FEET + 5, pos.getZ()), Blocks.IRON_CHAIN);
    }

    static void fill(ServerLevel level, BlockPos first, BlockPos last, Block block) {
        var state = block.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    static BlockPos at(BlockPos origin, Route.Cell cell) {
        return origin.offset(cell.x(), cell.y(), cell.z());
    }

    private static Route route(Route.Cell... positions) {
        return Route.of(List.of(positions));
    }

    private static Route.Cell step(int x, int z) {
        return new Route.Cell(x, 0, z);
    }

    private static void writeProgression(Path pack, boolean legacy) {
        try {
            write(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"The Last Shuttle adventure tools\",\"min_format\":[94,1],\"max_format\":[94,1]}}");
            write(pack.resolve("data/minecraft/tags/function/tick.json"),
                    "{\"values\":[\"walking_loom_escape:tick\"]}");
            var tick = new ArrayList<String>();
            if (legacy) {
                addLegacyGateFunctions(pack, tick);
            } else {
                tick.add("execute as @a[x=1,y=63,z=23,dx=14,dy=7,dz=26] if items entity @s weapon.mainhand walkingloom:route_banner"
                        + " unless items entity @s weapon.mainhand walkingloom:route_banner[minecraft:can_place_on={blocks:[\"walkingloom:route_lock\",\"walkingloom:bound_route_lock\"]}]"
                        + " run item modify entity @s weapon.mainhand " + PACK + ":place_practice_key");
                tick.add("execute as @a[x=1,y=63,z=16,dx=14,dy=7,dz=6] if items entity @s weapon.mainhand minecraft:smooth_sandstone"
                        + " unless items entity @s weapon.mainhand minecraft:smooth_sandstone[minecraft:can_place_on]"
                        + " run item modify entity @s weapon.mainhand " + PACK + ":place_cap");
                write(pack.resolve("data/" + PACK + "/item_modifier/place_practice_key.json"), """
                        {"function":"minecraft:set_components","components":{"minecraft:can_place_on":{
                          "blocks":["walkingloom:route_lock","walkingloom:bound_route_lock"]}}}
                        """);
            }
            tick.add("execute as @a[x=1,y=63,z=-47,dx=14,dy=7,dz=30] if items entity @s weapon.mainhand walkingloom:route_banner"
                    + " unless items entity @s weapon.mainhand walkingloom:route_banner[minecraft:can_place_on]"
                    + " run item modify entity @s weapon.mainhand " + PACK + ":place_key");
            tick.add("execute as @a[x=1,y=63,z=-63,dx=14,dy=7,dz=14] if items entity @s weapon.mainhand minecraft:smooth_sandstone"
                    + " unless items entity @s weapon.mainhand minecraft:smooth_sandstone[minecraft:can_place_on]"
                    + " run item modify entity @s weapon.mainhand " + PACK + ":place_cap");
            write(pack.resolve("data/" + PACK + "/function/tick.mcfunction"), String.join("\n", tick));
            write(pack.resolve("data/" + PACK + "/item_modifier/place_key.json"), """
                    {"function":"minecraft:set_components","components":{"minecraft:can_place_on":{
                      "blocks":"walkingloom:bound_route_lock"}}}
                    """.replace("walkingloom:bound_route_lock", legacy ? "walkingloom:route_lock" : "walkingloom:bound_route_lock"));
            write(pack.resolve("data/" + PACK + "/item_modifier/place_cap.json"), """
                    {"function":"minecraft:set_components","components":{"minecraft:can_place_on":{
                      "blocks":"minecraft:gold_block"}}}
                    """.replace("minecraft:gold_block", legacy ? "minecraft:gold_block" : "walkingloom:cap_socket"));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static void addLegacyGateFunctions(Path pack, List<String> tick) throws IOException {
        for (Room room : rooms(true)) {
            Route required = switch (room.number) {
                case 3 -> WEAVE;
                case 4 -> MATCH;
                case 5 -> EAST;
                default -> null;
            };
            String checkBanner = "";
            if (required != null) {
                String bannerPos = coordinates(room.lock().above());
                String cells = required.positions().stream().map(cell -> "{x:" + cell.x() + ",y:"
                        + cell.y() + ",z:" + cell.z() + "}").collect(java.util.stream.Collectors.joining(","));
                checkBanner = " if data block " + bannerPos + " {route:[" + cells + "]}"
                        + " unless data block " + bannerPos + " route[" + required.size() + "]";
            }
            String function = "room_" + room.number;
            tick.add("execute if block " + coordinates(room.lock()) + " walkingloom:route_lock[powered=true]"
                    + checkBanner + " unless block " + coordinates(room.latch()) + " minecraft:redstone_block"
                    + " run function " + PACK + ":" + function);
            write(pack.resolve("data/" + PACK + "/function/" + function + ".mcfunction"),
                    "setblock " + coordinates(room.latch()) + " minecraft:redstone_block\n"
                            + "setblock " + coordinates(room.indicator()) + " minecraft:verdant_froglight");
        }
    }

    private static String coordinates(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text + "\n");
    }

    record Room(int number, String name, int exitZ, int lockX, Direction facing, Block wall, Block trim, Block light) {
        BlockPos lock() {
            return new BlockPos(lockX, FEET, exitZ + 11);
        }

        BlockPos start() {
            return lock().relative(facing);
        }

        BlockPos door() {
            return new BlockPos(8, FEET, exitZ);
        }

        BlockPos latch() {
            return door().west();
        }

        BlockPos indicator() {
            return door().east(2).south().above(2);
        }
    }
}

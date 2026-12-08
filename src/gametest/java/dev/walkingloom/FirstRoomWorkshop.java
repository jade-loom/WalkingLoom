package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

import java.awt.Color;
import java.util.List;
import java.util.Objects;

import static dev.walkingloom.EscapeRooms.*;

final class FirstRoomWorkshop {
    static final BlockPos SPAWN = new BlockPos(8, FEET, 48);
    static final BlockPos PRACTICE_RECORD = new BlockPos(10, FEET, 47);
    static final BlockPos PRACTICE_LOOM = new BlockPos(14, FEET, 46);
    static final BlockPos BENCH_SUPPLIES = new BlockPos(13, FEET, 43);
    static final BlockPos SPOOL_LOCK = new BlockPos(5, FEET, 44);
    static final BlockPos FIRST_GATE = new BlockPos(8, FEET, 38);
    static final BlockPos LEVER = new BlockPos(9, FEET + 1, 39);
    static final BlockPos BOUND = new BlockPos(5, FEET, 32);
    static final BlockPos BOUND_SUPPLIES = new BlockPos(13, FEET, 32);
    static final BlockPos SECOND_GATE = new BlockPos(8, FEET, 23);
    static final BlockPos REPAIR_SUPPLIES = new BlockPos(12, FEET, 21);
    static final BlockPos REPAIR_SOCKET = new BlockPos(10, FEET - 1, 20);
    static final BlockPos WELCOME_PLAQUE = new BlockPos(8, FEET, 45);
    static final Route PRACTICE_REFERENCE = flatRoute(0, -1, 0, -2, 1, -2, 2, -2, 2, -3);
    static final Route PRACTICE_MATCH = flatRoute(0, -1, 0, -2, 1, -2, 2, -2, 3, -2);
    static final Route PRACTICE_WRONG = flatRoute(0, -1, 0, -2, -1, -2, -2, -2, -2, -1);
    static final int GUIDE_PANELS = 6;

    private FirstRoomWorkshop() {}

    static void build(ServerLevel level) {
        fill(level, new BlockPos(0, FEET - 1, 17), new BlockPos(16, FEET - 1, 50), Blocks.POLISHED_DEEPSLATE);
        fill(level, new BlockPos(0, FEET + 6, 17), new BlockPos(16, FEET + 6, 50), Blocks.DEEPSLATE_TILES);
        fill(level, new BlockPos(0, FEET, 50), new BlockPos(16, FEET + 5, 50), Blocks.POLISHED_ANDESITE);
        for (int x : List.of(0, 16)) {
            fill(level, new BlockPos(x, FEET, 17), new BlockPos(x, FEET + 5, 49), Blocks.POLISHED_ANDESITE);
            fill(level, new BlockPos(x, FEET + 3, 17), new BlockPos(x, FEET + 3, 49), WalkingLoom.WOVEN_PANEL);
        }
        for (int z : List.of(19, 28, 36, 42, 48)) {
            for (int x : List.of(1, 15)) {
                if (z == 19 || z == 48) {
                    level.setBlockAndUpdate(new BlockPos(x, FEET + 3, z), WalkingLoom.BOBBIN_LAMP.defaultBlockState());
                } else {
                    level.setBlockAndUpdate(new BlockPos(x, FEET + 3, z), Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState());
                }
            }
        }
        for (int z : List.of(18, 22, 27, 31, 35, 40, 44, 48)) {
            fill(level, new BlockPos(3, FEET + 6, z), new BlockPos(13, FEET + 6, z), WalkingLoom.WOVEN_PANEL);
            for (int x : List.of(4, 8, 12)) {
                level.setBlockAndUpdate(new BlockPos(x, FEET + 6, z), WalkingLoom.BOBBIN_LAMP.defaultBlockState());
            }
        }
        fill(level, new BlockPos(6, FEET, 16), new BlockPos(10, FEET + 3, 16), Blocks.AIR);
        for (var gate : List.of(FIRST_GATE, SECOND_GATE)) {
            int z = gate.getZ();
            fill(level, new BlockPos(1, FEET, z), new BlockPos(15, FEET + 5, z), Blocks.POLISHED_ANDESITE);
            fill(level, new BlockPos(6, FEET, z), new BlockPos(10, FEET + 3, z), Blocks.WAXED_CUT_COPPER);
            fill(level, new BlockPos(6, FEET + 3, z), new BlockPos(10, FEET + 3, z), WalkingLoom.WOVEN_PANEL);
            level.setBlockAndUpdate(gate.above(3), WalkingLoom.BOBBIN_LAMP.defaultBlockState());
        }

        markTrack(level, PRACTICE_RECORD, FIRST, Blocks.GOLD_BLOCK, Blocks.ORANGE_CONCRETE);
        markTrack(level, SPOOL_LOCK.north(), FIRST, WalkingLoom.START_TILE, Blocks.YELLOW_TERRACOTTA);
        markTrack(level, BOUND.north(), PRACTICE_MATCH, WalkingLoom.START_TILE, Blocks.LIGHT_BLUE_TERRACOTTA);
        level.setBlockAndUpdate(PRACTICE_LOOM, WalkingLoom.SHUTTLE_LOOM.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        level.setBlockAndUpdate(REPAIR_SOCKET, WalkingLoom.CAP_SOCKET.defaultBlockState());
        hangLamp(level, new BlockPos(13, FEET + 3, 44));
        hangLamp(level, new BlockPos(12, FEET + 3, 32));
        for (BlockPos rack : List.of(new BlockPos(2, FEET, 42), new BlockPos(14, FEET, 47),
                new BlockPos(12, FEET, 30), new BlockPos(12, FEET, 19))) {
            level.setBlockAndUpdate(rack, WalkingLoom.YARN_RACK.defaultBlockState());
        }
        plaque(level, WELCOME_PLAQUE, "IONA'S WORKSHOP", "Read the maps", "on both walls.");
        plaque(level, new BlockPos(13, FEET + 1, 43), "BENCH SUPPLIES");
        plaque(level, new BlockPos(13, FEET + 1, 32), "KEY TEST SUPPLIES");
        plaque(level, new BlockPos(12, FEET + 1, 21), "REPAIR SUPPLIES");

        mountGuides(level);
        reset(level);
    }

    static void reset(ServerLevel level) {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(1, FEET, 16, 16, FEET + 5, 50))
                .forEach(ItemEntity::discard);
        level.setBlockAndUpdate(SPOOL_LOCK, WalkingLoom.LOCK.defaultBlockState());
        level.setBlockAndUpdate(SPOOL_LOCK.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(BOUND, WalkingLoom.BOUND_LOCK.defaultBlockState());
        ((RouteLockEntity) Objects.requireNonNull(level.getBlockEntity(BOUND))).bind(PRACTICE_REFERENCE);
        banner(level, BOUND.above(), PRACTICE_WRONG, DyeColor.RED, Direction.NORTH);
        gate(level, FIRST_GATE, SPOOL_LOCK);
        gate(level, SECOND_GATE, BOUND);
        level.setBlockAndUpdate(LEVER, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                .setValue(LeverBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(REPAIR_SOCKET.above(), Blocks.AIR.defaultBlockState());
        barrel(level, BENCH_SUPPLIES, new ItemStack(WalkingLoom.SPOOL), new ItemStack(WalkingLoom.WORKSHOP_SPOOL),
                new ItemStack(Items.ORANGE_BANNER, 16), new ItemStack(Items.CYAN_BANNER, 16));
        barrel(level, BOUND_SUPPLIES, shears(level, false), new ItemStack(WalkingLoom.LENS),
                key(level, PRACTICE_MATCH, DyeColor.LIGHT_BLUE, "Practice key", false).copyWithCount(4),
                key(level, PRACTICE_WRONG, DyeColor.RED, "Low-match key", false), shears(level, false));
        barrel(level, REPAIR_SUPPLIES, repairSupplies(level, false));
    }

    private static void gate(ServerLevel level, BlockPos pos, BlockPos lock) {
        var door = WalkingLoom.ROUTE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(pos, door);
        level.setBlockAndUpdate(pos.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        ((RouteDoorEntity) Objects.requireNonNull(level.getBlockEntity(pos))).link(lock, true);
        level.setBlockAndUpdate(pos.west(), WalkingLoom.SHUTTLE_SEAL.defaultBlockState());
        ((ShuttleSealEntity) Objects.requireNonNull(level.getBlockEntity(pos.west()))).link(lock, 0);
    }

    private static void mountGuides(ServerLevel level) {
        var copper = new Color(0x82421f);
        var teal = new Color(0x235c50);
        var purple = new Color(0x56326a);
        map(level, 15, 46, Direction.WEST, "ARRIVAL", "Keeper's Journal", copper,
                "The journal is in your hotbar.",
                "Hold it and right-click the air.",
                "Read The First Thread, then",
                "try the Read margin button",
                "for an extra hint.",
                "",
                "The practice gates stay open.",
                "The journal tracks the five",
                "main rooms after practice.");
        map(level, 1, 46, Direction.EAST, "BENCH", "Record and weave", teal,
                "Take a Route Spool. On gold,",
                "right-click air to record.",
                "Walk orange. Click to save.",
                "Try Iona's Shuttle the same way.",
                "Iona's keys fit Adventure locks.",
                "",
                "Hold the recorded spool. Put a",
                "plain banner in your offhand (F).",
                "Sneak-right-click the loom.");
        map(level, 1, 41, Direction.EAST, "FIRST PRACTICE GATE", "Use a Route Banner", copper,
                "Sneak-place your woven banner",
                "on top of the copper Route Lock.",
                "Right-click its cloth to see",
                "the route. Esc shows floor marks.",
                "",
                "Empty your hand. Stand on cyan",
                "and right-click the lock block.",
                "Walk the banner's exact route.",
                "The yellow tiles are a guide.");
        map(level, 15, 39, Direction.WEST, "DOOR AND SEAL", "Try the lever", teal,
                "Flip the lever beside the gate.",
                "Watch the Route Door stay shut.",
                "Now walk your woven route.",
                "",
                "Only the paired lock opens it.",
                "The Shuttle Seal glows when",
                "a route is solved. In this world",
                "the gate then stays open.");
        map(level, 15, 34, Direction.WEST, "SECOND PRACTICE GATE", "Test a bound key", purple,
                "Purple remembers a reference.",
                "Use the Tension Lens on it.",
                "Test the low red key from cyan.",
                "",
                "Remove it with Selvedge Shears.",
                "Sneak-place the blue key on top.",
                "Read the lens again. 80% fits.",
                "On cyan, use the lock empty-",
                "handed. Walk the blue route.");
        map(level, 15, 19, Direction.WEST, "REPAIR BENCH", "Caps and chisel", copper,
                "Take a stone cap and chisel.",
                "Put a cap on the gold socket.",
                "Jump up onto the new step.",
                "",
                "Step down and break the cap",
                "with the chisel. Pick it up",
                "and place it again.",
                "",
                "Try the main lock beyond here.");
    }

    private static void map(ServerLevel level, int x, int z, Direction facing, String station,
                            String title, Color accent, String... lines) {
        WorkshopGuideMaps.mount(level, new BlockPos(x, FEET, z), facing,
                new WorkshopGuideMaps.Page(station, title, accent, List.of(lines)));
    }

    private static Route flatRoute(int... positions) {
        var cells = new java.util.ArrayList<Route.Cell>();
        for (int i = 0; i < positions.length; i += 2) {
            cells.add(new Route.Cell(positions[i], 0, positions[i + 1]));
        }
        return Route.of(cells);
    }
}

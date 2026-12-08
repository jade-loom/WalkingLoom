package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static dev.walkingloom.EscapeRooms.*;

final class MillRooms {
    static final List<BlockPos> BRIDGES = List.of(new BlockPos(7, FEET - 1, -71), new BlockPos(7, FEET - 1, -72));
    static final BlockPos BOBBIN_BARREL = new BlockPos(12, FEET, -84);
    static final BlockPos RELAY_BARREL = new BlockPos(12, FEET, -105);
    static final BlockPos RELAY_LOCK = new BlockPos(12, FEET, -98);
    static final BlockPos RELAY_DOOR = new BlockPos(8, FEET, -100);
    static final Route RELAY = relayRoute();
    static final Route FINALE = Route.of(List.of(
            new Route.Cell(0, 0, -1), new Route.Cell(0, 1, -2), new Route.Cell(1, 1, -2),
            new Route.Cell(2, 0, -2), new Route.Cell(2, 0, -3), new Route.Cell(2, 0, -4),
            new Route.Cell(1, 0, -4), new Route.Cell(0, 0, -4), new Route.Cell(-1, 0, -4),
            new Route.Cell(-1, 0, -5)));

    private MillRooms() {}

    static BlockPos bridgeLever(BlockPos bridge) {
        return bridge.east().above();
    }

    static void build(ServerLevel level) {
        plaque(level, new BlockPos(10, FEET, -68), "TENSION BRIDGE", "Throw both levers.", "Walk the cloth route.");
        plaque(level, new BlockPos(10, FEET, -84), "REVERSE BOBBIN", "Use it on the cloth.", "Then reread the map.");
        plaque(level, new BlockPos(8, FEET, -97), "SHUTTLE RELAY", "Walk the side lock's route.", "Cross before it shuts.");
        plaque(level, new BlockPos(9, FEET, -103), "FINAL PATTERN", "Reverse the cloth.", "Follow each rise and drop.");
        fill(level, new BlockPos(1, FEET, -100), new BlockPos(15, FEET + 5, -100), WalkingLoom.LINEN_PLASTER);
        fill(level, new BlockPos(7, FEET, -100), new BlockPos(9, FEET + 4, -100), WalkingLoom.LOOM_RIB);
        fill(level, new BlockPos(3, FEET + 3, -100), new BlockPos(13, FEET + 3, -100), WalkingLoom.SELVEDGE_WALL);
        for (int x : List.of(5, 8, 11)) {
            level.setBlockAndUpdate(new BlockPos(x, FEET + 2, -100), WalkingLoom.BOBBIN_LAMP.defaultBlockState());
        }
        for (BlockPos bridge : BRIDGES) {
            level.setBlockAndUpdate(bridge.below(), WalkingLoom.DYE_TILE.defaultBlockState());
            level.setBlockAndUpdate(bridge.east(), WalkingLoom.LOOM_RIB.defaultBlockState());
        }
        Room finalRoom = ROOMS.getLast();
        for (Route.Cell cell : FINALE.positions()) {
            if (cell.y() > 0) {
                level.setBlockAndUpdate(at(finalRoom.start(), cell).below(), WalkingLoom.TWILL_WALL.defaultBlockState());
            }
        }
        reset(level);
    }

    static void reset(ServerLevel level) {
        for (BlockPos bridge : BRIDGES) {
            level.setBlockAndUpdate(bridgeLever(bridge), Blocks.LEVER.defaultBlockState()
                    .setValue(LeverBlock.FACE, AttachFace.FLOOR));
            level.setBlockAndUpdate(bridge, WalkingLoom.LOOM_BRIDGE.defaultBlockState());
        }
        setupLock(level, ROOMS.get(5), FIRST, DyeColor.ORANGE, null, false);
        setupLock(level, ROOMS.get(6), MATCH.reversed().orElseThrow(), DyeColor.CYAN, MATCH, false);
        setupLock(level, ROOMS.get(7), FINALE.reversed().orElseThrow(), DyeColor.PURPLE, FINALE, false);
        barrel(level, BOBBIN_BARREL, new ItemStack(WalkingLoom.REVERSE_BOBBIN));
        barrel(level, RELAY_BARREL, new ItemStack(WalkingLoom.REVERSE_BOBBIN));

        level.setBlockAndUpdate(RELAY_LOCK, WalkingLoom.LOCK.defaultBlockState());
        banner(level, RELAY_LOCK.above(), RELAY, DyeColor.YELLOW, Direction.NORTH);
        level.setBlockAndUpdate(RELAY_LOCK.north().below(), WalkingLoom.START_TILE.defaultBlockState());
        var door = WalkingLoom.ROUTE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(RELAY_DOOR, door);
        level.setBlockAndUpdate(RELAY_DOOR.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        ((RouteDoorEntity) Objects.requireNonNull(level.getBlockEntity(RELAY_DOOR))).link(RELAY_LOCK, false);
    }

    private static Route relayRoute() {
        var cells = new ArrayList<Route.Cell>();
        for (int x = -1; x >= -10; x--) {
            cells.add(new Route.Cell(x, 0, 0));
        }
        cells.add(new Route.Cell(-9, 0, 0));
        cells.add(new Route.Cell(-8, 0, 0));
        return Route.of(cells);
    }
}

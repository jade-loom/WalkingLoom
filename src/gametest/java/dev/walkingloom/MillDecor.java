package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static dev.walkingloom.EscapeRooms.FEET;
import static dev.walkingloom.EscapeRooms.fill;
import static dev.walkingloom.EscapeRooms.hangLamp;
import static dev.walkingloom.WalkingLoom.*;

final class MillDecor {
    private record Palette(Block plaster, Block textile, Block glass, Block base, Block sample) {}

    private static final List<Palette> ROOMS = List.of(
            new Palette(LINEN_PLASTER, TWILL_WALL, Blocks.YELLOW_STAINED_GLASS, WARP_BOARD, Blocks.POTTED_DANDELION),
            new Palette(INDIGO_PLASTER, TWILL_WALL, Blocks.LIGHT_BLUE_STAINED_GLASS, DYE_TILE, Blocks.POTTED_FERN),
            new Palette(LINEN_PLASTER, SELVEDGE_WALL, Blocks.ORANGE_STAINED_GLASS, WARP_BOARD, YARN_RACK),
            new Palette(MADDER_PLASTER, SELVEDGE_WALL, Blocks.PINK_STAINED_GLASS, SHUTTLE_PARQUET, Blocks.POTTED_ALLIUM),
            new Palette(INDIGO_PLASTER, TWILL_WALL, Blocks.CYAN_STAINED_GLASS, LOOM_RIB, Blocks.POTTED_FERN),
            new Palette(LINEN_PLASTER, TWILL_WALL, Blocks.ORANGE_STAINED_GLASS, LOOM_RIB, YARN_RACK),
            new Palette(MADDER_PLASTER, SELVEDGE_WALL, Blocks.MAGENTA_STAINED_GLASS, WARP_BOARD, Blocks.POTTED_ALLIUM),
            new Palette(INDIGO_PLASTER, SELVEDGE_WALL, Blocks.YELLOW_STAINED_GLASS, DYE_TILE, YARN_RACK));

    private MillDecor() {}

    static void room(ServerLevel level, int number, int north) {
        Palette palette = ROOMS.get(number - 1);
        int south = north + 15;
        shell(level, palette, north + 1, south);
        fill(level, new BlockPos(0, FEET, north), new BlockPos(16, FEET + 5, north), palette.plaster());
        fill(level, new BlockPos(7, FEET, north), new BlockPos(9, FEET + 3, north), LOOM_RIB);
        fill(level, new BlockPos(5, FEET + 4, north), new BlockPos(11, FEET + 4, north), palette.textile());
        for (int x : List.of(5, 11)) {
            put(level, x, FEET + 3, north, BOBBIN_LAMP);
        }

        int carpetX = number % 2 == 0 ? 9 : 6;
        fill(level, new BlockPos(carpetX, FEET - 1, north + 4),
                new BlockPos(carpetX + 1, FEET - 1, north + 11), palette.base());
        for (int x : List.of(3, 13)) {
            put(level, x, FEET - 1, north + 4, DYE_TILE);
            put(level, x, FEET - 1, north + 10, DYE_TILE);
        }

        lightbox(level, palette, number % 2 == 0 ? 16 : 0, north + 4);
        lightbox(level, palette, number % 2 == 0 ? 0 : 16, north + 10);
        display(level, palette, 1, north + 6);
        display(level, palette, 15, north + 13);
        beam(level, north + 4);
        beam(level, north + 11);
        hangLamp(level, new BlockPos(number % 2 == 0 ? 5 : 11, FEET + 4, north + 7));
        furnish(level, palette, number, north);
    }

    static void workshop(ServerLevel level) {
        shell(level, ROOMS.get(0), 17, 22);
        shell(level, ROOMS.get(1), 24, 37);
        shell(level, ROOMS.get(2), 39, 50);
        fill(level, new BlockPos(0, FEET, 50), new BlockPos(16, FEET + 5, 50), LINEN_PLASTER);
        fill(level, new BlockPos(4, FEET + 1, 50), new BlockPos(12, FEET + 1, 50), SELVEDGE_WALL);
        for (int z : List.of(20, 26, 34, 41, 46, 49)) {
            beam(level, z);
        }
        for (int z : List.of(20, 31, 41, 48)) {
            for (int x : List.of(4, 12)) {
                hangLamp(level, new BlockPos(x, FEET + 4, z));
            }
        }
        lightbox(level, ROOMS.get(2), 0, 47);
        lightbox(level, ROOMS.get(2), 16, 47);
        for (int x : List.of(3, 13)) {
            put(level, x, FEET, 49, WARP_BOARD);
            put(level, x, FEET + 1, 49, x == 3 ? Blocks.POTTED_FERN : Blocks.POTTED_ALLIUM);
        }
        for (int x : List.of(3, 4, 11, 12)) {
            for (int z = 45; z < 50; z++) {
                put(level, x, FEET - 1, z, DYE_TILE);
            }
        }
    }

    private static void shell(ServerLevel level, Palette palette, int north, int south) {
        fill(level, new BlockPos(0, FEET + 6, north), new BlockPos(16, FEET + 6, south), LINEN_PLASTER);
        for (int x : List.of(0, 16)) {
            fill(level, new BlockPos(x, FEET, north), new BlockPos(x, FEET + 5, south), palette.plaster());
            fill(level, new BlockPos(x, FEET, north), new BlockPos(x, FEET, south), palette.base());
            fill(level, new BlockPos(x, FEET + 5, north), new BlockPos(x, FEET + 5, south), LOOM_RIB);
        }
    }

    private static void lightbox(ServerLevel level, Palette palette, int wall, int start) {
        int outside = wall == 0 ? -1 : 17;
        fill(level, new BlockPos(wall, FEET + 1, start), new BlockPos(wall, FEET + 4, start + 2), LOOM_RIB);
        for (int z = start; z <= start + 2; z++) {
            put(level, outside, FEET + 3, z, BOBBIN_LAMP);
            put(level, wall, FEET + 3, z, z == start + 1 ? Blocks.WHITE_STAINED_GLASS : palette.glass());
            put(level, wall, FEET + 2, z, palette.glass());
        }
    }

    private static void display(ServerLevel level, Palette palette, int x, int center) {
        int wall = x == 1 ? 0 : 16;
        fill(level, new BlockPos(wall, FEET + 1, center - 1),
                new BlockPos(wall, FEET + 3, center + 1), palette.textile());
        put(level, x, FEET, center, WARP_BOARD);
        put(level, x, FEET + 1, center, palette.sample());
        put(level, x, FEET + 4, center, BOBBIN_LAMP);
    }

    private static void furnish(ServerLevel level, Palette palette, int number, int north) {
        int left = number % 2 == 0 ? 11 : 2;
        int end = left + 3;
        fill(level, new BlockPos(left, FEET + 1, north),
                new BlockPos(end, FEET + 4, north), LOOM_RIB);
        fill(level, new BlockPos(left + 1, FEET + 2, north),
                new BlockPos(end - 1, FEET + 3, north), palette.textile());
        fill(level, new BlockPos(left, FEET, north + 1),
                new BlockPos(end, FEET, north + 1), WARP_BOARD);
        put(level, left, FEET + 1, north + 1, palette.sample());
        put(level, end, FEET + 1, north + 1, number == 6 ? LOOM_BRIDGE : YARN_RACK);

        int opposite = number % 2 == 0 ? 3 : 13;
        put(level, opposite, FEET, north + 2, LOOM_RIB);
        put(level, opposite, FEET + 1, north + 2, number == 7 ? Blocks.POTTED_ALLIUM : WOVEN_PANEL);
        put(level, opposite, FEET + 3, north, BOBBIN_LAMP);
        if (number == 4 || number == 7) {
            for (int x : List.of(5, 6, 10, 11)) {
                put(level, x, FEET - 1, north + 8, DYE_TILE);
            }
        }
    }

    private static void beam(ServerLevel level, int z) {
        fill(level, new BlockPos(1, FEET + 5, z), new BlockPos(15, FEET + 5, z), LOOM_RIB);
        for (int x : List.of(1, 15)) {
            put(level, x, FEET + 4, z, LOOM_RIB);
        }
    }

    private static void put(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlockAndUpdate(new BlockPos(x, y, z), block.defaultBlockState());
    }
}

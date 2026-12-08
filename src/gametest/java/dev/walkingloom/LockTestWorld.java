package dev.walkingloom;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;

final class LockTestWorld {
    static final String WORLD_NAME = "Walking Loom Lock Test";
    private static final String WALL_TILE_TAG = "walkingloom.guide_tile";
    private static final List<String> POCKET_GUIDE_NAMES =
            List.of("Guide 1 · Route Lock", "Guide 2 · Bound Route Lock", "Guide 3 · The 80% Match");
    private static final int FLOOR = -61;
    private static final int FEET = FLOOR + 1;
    private static final BlockPos STANDARD_LOCK = new BlockPos(5, FEET, 3);
    private static final BlockPos BOUND_LOCK = new BlockPos(20, FEET, 3);
    private static final Route STANDARD = Route.of(List.of(new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 1, -1), new Route.Cell(2, 1, -2), new Route.Cell(1, 1, -2)));
    private static final Route REFERENCE = Route.of(List.of(new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 0, -1), new Route.Cell(2, 0, -2), new Route.Cell(1, 0, -2)));
    private static final Route MATCH = Route.of(List.of(new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 0, -1), new Route.Cell(2, 0, -2), new Route.Cell(3, 0, -2)));
    private static final Route REJECT = Route.of(List.of(new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 0, -1), new Route.Cell(3, 0, -1), new Route.Cell(4, 0, -1)));

    private LockTestWorld() {}

    static void create(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            settings.setName(WORLD_NAME);
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
        }).create()) {
            var server = world.getServer();
            context.getInput().resizeWindow(1280, 720);
            server.runCommand("fill 0 -61 -5 26 -61 14 minecraft:smooth_stone");
            server.runCommand("fill 0 -61 -5 26 -61 -5 minecraft:polished_deepslate");
            server.runCommand("fill 0 -61 14 26 -61 14 minecraft:polished_deepslate");
            server.runCommand("fill 16 -61 6 25 -61 6 minecraft:purple_concrete");
            server.runCommand("fill 1 -61 6 10 -61 6 minecraft:orange_concrete");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runOnServer(game -> populate(game.overworld(), game.getPlayerList().getPlayers().getFirst()));
            server.runCommand("tp @p 12.5 -60 13.55 180 -4");
            context.waitFor(client -> client.player.isCreative() && client.player.getBlockZ() == 13
                    && client.player.getInventory().getItem(0).has(DataComponents.MAP_ID)
                    && client.level.getBlockState(STANDARD_LOCK).is(WalkingLoom.LOCK)
                    && client.level.getBlockState(BOUND_LOCK).is(WalkingLoom.BOUND_LOCK));
            context.waitTicks(20);
            context.takeScreenshot("lock-test-map-wall");
            server.runCommand("tp @p 12.5 -60 13.55 180 48");
            context.getInput().pressKey(options -> options.keyHotbarSlots[2]);
            context.waitFor(client -> client.player.getMainHandItem().has(DataComponents.MAP_ID));
            context.waitTicks(12);
            context.takeScreenshot("lock-test-held-map");
            context.getInput().pressKey(options -> options.keyHotbarSlots[6]);
            server.runCommand("tp @p 12.5 -60 13.55 180 -4");
            context.waitTicks(8);
        }
    }

    private static void populate(ServerLevel level, ServerPlayer player) {
        if (!REFERENCE.matchesAtLeastEightyPercent(MATCH) || REFERENCE.matchesAtLeastEightyPercent(REJECT)) {
            throw new IllegalStateException("The selected banners do not match the guide examples");
        }

        ItemStack standardBanner = banner(STANDARD, DyeColor.ORANGE, "Standard Route");
        ItemStack referenceBanner = banner(REFERENCE, DyeColor.PURPLE, "Reference Banner · 100%");
        ItemStack matchBanner = banner(MATCH, DyeColor.LIME, "Matching Banner · 80%");
        ItemStack rejectBanner = banner(REJECT, DyeColor.RED, "Rejected Banner · 60%");

        placeLock(level, STANDARD_LOCK, WalkingLoom.LOCK, standardBanner);
        placeLock(level, BOUND_LOCK, WalkingLoom.BOUND_LOCK, matchBanner);
        RouteLockEntity bound = (RouteLockEntity) Objects.requireNonNull(level.getBlockEntity(BOUND_LOCK));
        bound.bind(REFERENCE);

        for (Route.Cell cell : STANDARD.positions()) {
            if (cell.y() == 1) {
                level.setBlockAndUpdate(STANDARD_LOCK.north().offset(cell.x(), 0, cell.z()),
                        Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(new BlockPos(21, FLOOR, 0), Blocks.PURPLE_CONCRETE.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(23, FLOOR, 0), Blocks.LIME_CONCRETE.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(24, FLOOR, 1), Blocks.RED_CONCRETE.defaultBlockState());

        sign(level, new BlockPos(5, FEET, 6), "ROUTE LOCK", "Orange banner", "Start on cyan");
        sign(level, new BlockPos(20, FEET, 6), "BOUND ROUTE LOCK", "Lime banner installed", "Swap test banners", "Start on cyan");
        installWallGuides(level);
        sign(level, new BlockPos(12, FEET + 3, 7), "WALKING LOOM", "Creative lock test", "Guide maps below");

        var inventory = player.getInventory();
        List<BufferedImage> pocketGuides = guidePages(1);
        for (int i = 0; i < pocketGuides.size(); i++) {
            ItemStack map = guideMap(level, pocketGuides.get(i));
            map.set(DataComponents.CUSTOM_NAME, Component.literal(POCKET_GUIDE_NAMES.get(i)));
            inventory.setItem(i, map);
        }
        inventory.setItem(3, referenceBanner.copyWithCount(16));
        inventory.setItem(4, matchBanner.copyWithCount(16));
        inventory.setItem(5, rejectBanner.copyWithCount(16));
        inventory.setSelectedSlot(6);
    }

    private static ItemStack banner(Route route, DyeColor color, String name) {
        ItemStack stack = new ItemStack(WalkingLoom.BANNER_ITEM);
        stack.set(WalkingLoom.ROUTE, route);
        stack.set(DataComponents.BASE_COLOR, color);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void placeLock(ServerLevel level, BlockPos pos, RouteLockBlock lock, ItemStack banner) {
        level.setBlockAndUpdate(pos.north().below(), Blocks.CYAN_CONCRETE.defaultBlockState());
        level.setBlockAndUpdate(pos, lock.defaultBlockState().setValue(RouteLockBlock.FACING, Direction.NORTH));
        var bannerState = WalkingLoom.BANNER.defaultBlockState().setValue(RouteBannerBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(pos.above(), bannerState);
        var bannerEntity = Objects.requireNonNull(level.getBlockEntity(pos.above()));
        bannerEntity.applyComponentsFromItemStack(banner);
        bannerEntity.setChanged();
        level.sendBlockUpdated(pos.above(), bannerState, bannerState, 2);

        var door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
        level.setBlockAndUpdate(pos.west(2), door);
        level.setBlockAndUpdate(pos.west(2).above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        level.setBlockAndUpdate(pos.west(), Blocks.REDSTONE_WIRE.defaultBlockState());
    }

    private static void sign(ServerLevel level, BlockPos pos, String... lines) {
        level.setBlockAndUpdate(pos, Blocks.SPRUCE_SIGN.defaultBlockState());
        var sign = (SignBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
        sign.updateText(text -> {
            for (int i = 0; i < lines.length; i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            return text;
        }, true);
        sign.setWaxed(true);
    }

    static boolean installWallGuides(ServerLevel level) {
        AABB area = new AABB(8, FEET, 8, 18, FEET + 3, 9);
        List<HangingEntity> exhibits = level.getEntitiesOfClass(HangingEntity.class, area, entity -> true);
        if (exhibits.stream().anyMatch(entity -> entity.getTags().contains(WALL_TILE_TAG))) {
            return false;
        }
        for (HangingEntity entity : exhibits) {
            if (!(entity instanceof ItemFrame frame) || !POCKET_GUIDE_NAMES.contains(frame.getItem().getHoverName().getString())) {
                throw new IllegalStateException("Another decoration occupies the guide wall");
            }
        }

        for (int x = 8; x <= 17; x++) {
            for (int y = FEET; y <= FEET + 2; y++) {
                var backing = level.getBlockState(new BlockPos(x, y, 7));
                if (!backing.isAir() && !backing.is(Blocks.STRIPPED_SPRUCE_WOOD)) {
                    throw new IllegalStateException("A different block occupies the guide wall");
                }
                if (!level.getBlockState(new BlockPos(x, y, 8)).isAir()) {
                    throw new IllegalStateException("A block is in front of the guide wall");
                }
            }
        }
        List<BufferedImage> panels = guidePages(2);
        for (HangingEntity exhibit : exhibits) {
            exhibit.discard();
        }
        for (int x = 8; x <= 17; x++) {
            for (int y = FEET; y <= FEET + 2; y++) {
                level.setBlockAndUpdate(new BlockPos(x, y, 7), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
            }
        }
        for (int i = 0; i < panels.size(); i++) {
            placePanel(level, panels.get(i), 9 + i * 3);
        }
        return true;
    }

    private static List<BufferedImage> guidePages(int scale) {
        return List.of(LockTestGuide.routePage(STANDARD, false, scale), LockTestGuide.routePage(REFERENCE, true, scale),
                LockTestGuide.matchPage(REFERENCE, MATCH, REJECT, scale));
    }

    private static void placePanel(ServerLevel level, BufferedImage panel, int left) {
        int size = LockTestGuide.SIZE;
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 2; column++) {
                var tile = panel.getSubimage(column * size, row * size, size, size);
                var frame = new ItemFrame(EntityType.GLOW_ITEM_FRAME, level,
                        new BlockPos(left + column, FEET + 2 - row, 8), Direction.SOUTH);
                frame.addTag(WALL_TILE_TAG);
                frame.setItem(guideMap(level, tile), false);
                if (!level.addFreshEntity(frame)) {
                    throw new IllegalStateException("Could not place a guide tile");
                }
            }
        }
    }

    private static ItemStack guideMap(ServerLevel level, BufferedImage image) {
        ItemStack map = MapItem.create(level, 12, 8, (byte) 0, false, false);
        var id = Objects.requireNonNull(map.get(DataComponents.MAP_ID));
        var data = Objects.requireNonNull(MapItem.getSavedData(map, level));
        data.colors = LockTestGuide.mapColors(image);
        var locked = data.locked();
        locked.setDirty();
        level.setMapData(id, locked);

        return map;
    }
}

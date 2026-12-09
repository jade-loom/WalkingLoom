package dev.walkingloom;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class LoomGameTest {
    private static final BlockPos RECORD_AT = new BlockPos(1, 2, 4);
    private static final BlockPos LOCK = new BlockPos(2, 2, 6);
    private static final BlockPos DOOR = new BlockPos(0, 2, 6);
    private static final BlockPos LOOM = new BlockPos(6, 2, 5);
    private static final List<Route.Cell> FLAT = List.of(
            new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 0, -1), new Route.Cell(2, 0, -2));
    private static final List<Route.Cell> RAISED = List.of(
            new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 1, -1), new Route.Cell(2, 1, -2));
    private static final List<Route.Cell> EIGHT_MOVE_LOOP = List.of(
            new Route.Cell(1, 0, 0), new Route.Cell(2, 0, 0),
            new Route.Cell(2, 0, -1), new Route.Cell(2, 0, -2),
            new Route.Cell(1, 0, -2), new Route.Cell(0, 0, -2),
            new Route.Cell(0, 0, -1), Route.Cell.ORIGIN);

    @GameTest
    public void twillAndWovenPanelCraftSeparately(GameTestHelper test) {
        var cyanWool = new ItemStack(Blocks.CYAN_WOOL);
        var copper = new ItemStack(Items.COPPER_INGOT);
        var panel = CraftingInput.of(2, 1, List.of(cyanWool, copper));
        var twill = CraftingInput.of(3, 1, List.of(cyanWool, copper, new ItemStack(Items.STRING)));
        var level = test.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var panelResult = recipes.getRecipeFor(RecipeType.CRAFTING, panel, level).orElseThrow().value().assemble(panel, level.registryAccess());
        var twillResult = recipes.getRecipeFor(RecipeType.CRAFTING, twill, level).orElseThrow().value().assemble(twill, level.registryAccess());
        test.assertTrue(panelResult.is(WalkingLoom.WOVEN_PANEL_ITEM) && panelResult.getCount() == 4,
                "cyan wool and copper should produce four Woven Panels");
        test.assertTrue(twillResult.is(WalkingLoom.TWILL_WALL.asItem()) && twillResult.getCount() == 4,
                "adding string should produce four Twill Walls");
        test.succeed();
    }

    @GameTest
    public void yarnRackCollidesWithinItsFrame(GameTestHelper test) {
        test.setBlock(RECORD_AT, WalkingLoom.YARN_RACK);
        var collision = test.getBlockState(RECORD_AT).getCollisionShape(test.getLevel(), test.absolutePos(RECORD_AT));
        test.assertTrue(!collision.isEmpty(), "the rack stops players walking through it");
        var bounds = collision.bounds();
        test.assertTrue(bounds.minZ == 3.0 / 16 && bounds.maxZ == 13.0 / 16 && bounds.maxY == 15.0 / 16,
                "the rack stays inside the visible frame");
        test.succeed();
    }

    @GameTest(maxTicks = 80)
    public void recordsWeavesAndPowersAnIronDoor(GameTestHelper test) {
        floor(test);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        ItemStack banner = weave(test, player, record(test, player, FLAT));
        install(test, player, LOCK, Direction.NORTH, banner);
        test.setBlock(LOCK.west(), Blocks.REDSTONE_WIRE);
        test.setBlock(DOOR, Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST));
        test.setBlock(DOOR.above(), test.getBlockState(DOOR).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        BlockPos start = begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, FLAT.subList(0, 3), 0);
        assertPowered(test, LOCK, false);
        walk(test, player, start, FLAT.subList(3, 4), 0);
        assertPowered(test, LOCK, true);
        test.assertBlockProperty(LOCK.west(), net.minecraft.world.level.block.RedStoneWireBlock.POWER, 15);
        test.assertBlockProperty(DOOR, DoorBlock.OPEN, true);
        test.runAfterDelay(39, () -> assertPowered(test, LOCK, true));
        test.runAfterDelay(41, () -> {
            assertPowered(test, LOCK, false);
            test.assertBlockProperty(DOOR, DoorBlock.OPEN, false);
            test.succeed();
        });
        remove(test, player);
    }

    @GameTest(maxTicks = 75)
    public void routeDoorOpensOnlyForItsPairedLock(GameTestHelper test) {
        floor(test);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        Route route = Route.of(FLAT);
        install(test, player, LOCK, Direction.NORTH, bannerWithRoute(route, DyeColor.CYAN));

        BlockPos decoy = DOOR.east();
        test.setBlock(decoy, WalkingLoom.BOUND_LOCK.defaultBlockState());
        test.setBlock(DOOR.south(), Blocks.REDSTONE_BLOCK);
        move(test, player, DOOR.north());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WalkingLoom.ROUTE_DOOR_ITEM));
        click(test, player, DOOR.below(), Direction.UP);
        test.assertBlockPresent(WalkingLoom.ROUTE_DOOR, DOOR);
        test.assertBlockPresent(WalkingLoom.ROUTE_DOOR, DOOR.above());
        assertDoorOpen(test, false);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WalkingLoom.LENS));
        player.setShiftKeyDown(true);
        click(test, player, LOCK, Direction.NORTH);
        click(test, player, DOOR.above(), Direction.NORTH);
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(test, player, DOOR, Direction.NORTH);
        assertDoorOpen(test, false);

        var door = test.getBlockEntity(DOOR, RouteDoorEntity.class);
        var registries = test.getLevel().registryAccess();
        var fromSave = BlockEntity.loadStatic(door.getBlockPos(), door.getBlockState(),
                door.saveWithFullMetadata(registries), registries);
        test.getLevel().setBlockEntity(fromSave);

        test.getBlockEntity(decoy, RouteLockEntity.class).pulse(route);
        test.runAfterDelay(3, () -> {
            assertPowered(test, decoy, true);
            assertDoorOpen(test, false);
            BlockPos start = begin(test, player, LOCK, Direction.NORTH);
            walk(test, player, start, FLAT, 0);
            assertPowered(test, LOCK, true);
            remove(test, player);
        });
        test.runAfterDelay(6, () -> assertDoorOpen(test, true));
        test.runAfterDelay(42, () -> assertDoorOpen(test, true));
        test.runAfterDelay(45, () -> {
            assertDoorOpen(test, false);
            test.succeed();
        });
    }

    @GameTest
    public void brassPlaqueKeepsItsInscriptionWhenMoved(GameTestHelper test) {
        floor(test);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        BlockPos first = new BlockPos(4, 2, 4);
        BlockPos second = first.east();
        var engraved = List.of("Weaver's practice");
        var namedPlate = new ItemStack(WalkingLoom.BRASS_PLAQUE_ITEM);
        namedPlate.set(DataComponents.CUSTOM_NAME, Component.literal(engraved.getFirst()));
        move(test, player, first.south());
        player.setItemInHand(InteractionHand.MAIN_HAND, namedPlate);
        click(test, player, first.below(), Direction.UP);
        var plaque = test.getBlockEntity(first, WorkshopPlaqueEntity.class);
        test.assertValueEqual(plaque.lines(), engraved, "anvil name as the plaque inscription");
        test.getLevel().destroyBlock(test.absolutePos(first), true);
        var recovered = test.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(WalkingLoom.BRASS_PLAQUE_ITEM)).findFirst().orElseThrow().copy();
        test.assertValueEqual(recovered.get(WalkingLoom.PLAQUE_LINES), engraved, "inscription on the dropped plaque");
        player.setItemInHand(InteractionHand.MAIN_HAND, recovered);
        click(test, player, second.below(), Direction.UP);
        test.assertValueEqual(test.getBlockEntity(second, WorkshopPlaqueEntity.class).lines(), engraved, "replaced plaque inscription");
        remove(test, player);
        test.succeed();
    }

    private static void assertDoorOpen(GameTestHelper test, boolean opened) {
        test.assertBlockProperty(DOOR, DoorBlock.OPEN, opened);
        test.assertBlockProperty(DOOR.above(), DoorBlock.OPEN, opened);
    }

    @GameTest
    public void requiresTheLedgeAndRotatesAtAnotherLocation(GameTestHelper test) {
        floor(test);
        ledge(test, RECORD_AT, 0);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        ItemStack banner = weave(test, player, record(test, player, RAISED));
        BlockPos rotatedLock = new BlockPos(1, 2, 4);
        install(test, player, rotatedLock, Direction.EAST, banner);
        BlockPos start = begin(test, player, rotatedLock, Direction.EAST);
        walk(test, player, start, FLAT, 1);
        assertPowered(test, rotatedLock, false);
        ledge(test, start, 1);
        begin(test, player, rotatedLock, Direction.EAST);
        walk(test, player, start, RAISED, 1);
        assertPowered(test, rotatedLock, true);
        remove(test, player);
        test.succeed();
    }

    @GameTest
    public void rejectsWrongReversedSkippedAndReplacedBannerAttempts(GameTestHelper test) {
        floor(test);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        ItemStack banner = weave(test, player, record(test, player, FLAT));
        install(test, player, LOCK, Direction.NORTH, banner);
        BlockPos start = begin(test, player, LOCK, Direction.NORTH);
        move(test, player, start.west());
        walk(test, player, start, FLAT, 0);
        assertPowered(test, LOCK, false);

        begin(test, player, LOCK, Direction.NORTH);
        move(test, player, start.south());
        move(test, player, start.south(2));
        move(test, player, start.south(2).west());
        move(test, player, start.south(2).west(2));
        assertPowered(test, LOCK, false);

        begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, FLAT.subList(1, 4), 0);
        assertPowered(test, LOCK, false);

        begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, FLAT.subList(0, 1), 0);
        RouteBannerEntity placed = test.getBlockEntity(LOCK.above(), RouteBannerEntity.class);
        var saved = placed.saveWithFullMetadata(test.getLevel().registryAccess());
        var decoded = (RouteBannerEntity) BlockEntity.loadStatic(placed.getBlockPos(), placed.getBlockState(), saved,
                test.getLevel().registryAccess());
        test.assertValueEqual(decoded.route(), Route.of(FLAT), "saved banner route");
        test.assertValueEqual(decoded.color(), DyeColor.CYAN, "saved banner dye");

        test.getLevel().destroyBlock(test.absolutePos(LOCK.above()), true);
        ItemStack recovered = test.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(WalkingLoom.BANNER_ITEM)).findFirst().orElseThrow();
        test.assertValueEqual(recovered.get(WalkingLoom.ROUTE), Route.of(FLAT), "survival drop route");
        test.assertValueEqual(recovered.get(DataComponents.BASE_COLOR), DyeColor.CYAN, "survival drop dye");
        placeBanner(test, player, LOCK, recovered.copy());
        walk(test, player, start, FLAT.subList(1, 4), 0);
        assertPowered(test, LOCK, false);

        begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, FLAT, 0);
        assertPowered(test, LOCK, true);
        remove(test, player);
        test.succeed();
    }

    @GameTest(maxTicks = 120)
    public void playersAttemptIndependentlyAndRefreshTheLongerPulse(GameTestHelper test) {
        floor(test);
        ServerPlayer first = test.makeMockServerPlayerInLevel();
        ServerPlayer second = test.makeMockServerPlayerInLevel();
        ItemStack banner = weave(test, first, record(test, first, EIGHT_MOVE_LOOP));
        install(test, first, LOCK, Direction.NORTH, banner);
        BlockPos start = begin(test, first, LOCK, Direction.NORTH);
        begin(test, second, LOCK, Direction.NORTH);
        walk(test, first, start, EIGHT_MOVE_LOOP, 0);
        assertPowered(test, LOCK, true);
        test.runAfterDelay(20, () -> {
            walk(test, second, start, EIGHT_MOVE_LOOP, 0);
            assertPowered(test, LOCK, true);
            remove(test, first);
            remove(test, second);
        });
        test.runAfterDelay(99, () -> assertPowered(test, LOCK, true));
        test.runAfterDelay(101, () -> {
            assertPowered(test, LOCK, false);
            test.succeed();
        });
    }

    @GameTest
    public void boundLockKeepsItsReferenceAndAcceptsAnEightyPercentBanner(GameTestHelper test) {
        floor(test);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        List<Route.Cell> referenceMoves = List.of(FLAT.get(0), FLAT.get(1), FLAT.get(2), FLAT.get(3), new Route.Cell(1, 0, -2));
        List<Route.Cell> matchingMoves = List.of(FLAT.get(0), FLAT.get(1), FLAT.get(2), FLAT.get(3), new Route.Cell(3, 0, -2));
        List<Route.Cell> wrongMoves = List.of(FLAT.get(0), FLAT.get(1), FLAT.get(2), new Route.Cell(3, 0, -1), new Route.Cell(4, 0, -1));
        Route reference = Route.of(referenceMoves);
        test.setBlock(LOCK, WalkingLoom.BOUND_LOCK.defaultBlockState());
        placeBanner(test, player, LOCK, bannerWithRoute(reference, DyeColor.CYAN));

        BlockPos start = begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, referenceMoves, 0);
        assertPowered(test, LOCK, false);

        move(test, player, start);
        player.setShiftKeyDown(true);
        click(test, player, LOCK, Direction.NORTH);
        player.setShiftKeyDown(false);
        var paired = test.getBlockEntity(LOCK, RouteLockEntity.class);
        test.assertValueEqual(paired.boundRoute(), reference, "paired reference");

        var registries = test.getLevel().registryAccess();
        var decoded = (RouteLockEntity) BlockEntity.loadStatic(paired.getBlockPos(), paired.getBlockState(),
                paired.saveWithFullMetadata(registries), registries);
        test.assertValueEqual(decoded.boundRoute(), reference, "saved lock reference");

        test.getLevel().destroyBlock(test.absolutePos(LOCK), true);
        ItemStack recovered = test.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(WalkingLoom.BOUND_LOCK_ITEM)).findFirst().orElseThrow().copy();
        test.assertValueEqual(recovered.get(WalkingLoom.ROUTE), reference, "reference on recovered lock");
        player.setYRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, recovered);
        click(test, player, LOCK.below(), Direction.UP);
        test.assertBlockPresent(WalkingLoom.BOUND_LOCK, LOCK);
        test.assertValueEqual(test.getBlockEntity(LOCK, RouteLockEntity.class).boundRoute(), reference,
                "reference after replacing recovered lock");

        placeBanner(test, player, LOCK, bannerWithRoute(Route.of(wrongMoves), DyeColor.RED));
        begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, wrongMoves, 0);
        assertPowered(test, LOCK, false);
        test.getLevel().destroyBlock(test.absolutePos(LOCK.above()), true);

        placeBanner(test, player, LOCK, bannerWithRoute(Route.of(matchingMoves), DyeColor.LIME));
        begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, referenceMoves, 0);
        assertPowered(test, LOCK, false);
        begin(test, player, LOCK, Direction.NORTH);
        walk(test, player, start, matchingMoves, 0);
        assertPowered(test, LOCK, true);
        remove(test, player);
        test.succeed();
    }

    private static ItemStack bannerWithRoute(Route route, DyeColor color) {
        ItemStack banner = new ItemStack(WalkingLoom.BANNER_ITEM);
        banner.set(WalkingLoom.ROUTE, route);
        banner.set(DataComponents.BASE_COLOR, color);
        return banner;
    }

    private static void floor(GameTestHelper test) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                test.setBlock(x, 1, z, Blocks.STONE);
            }
        }
        test.setBlock(LOOM, Blocks.LOOM);
    }

    private static void ledge(GameTestHelper test, BlockPos origin, int turns) {
        for (Route.Cell cell : RAISED.subList(2, 4)) {
            test.setBlock(at(origin, cell.rotate(turns)).below(), Blocks.STONE);
        }
    }

    private static ItemStack record(GameTestHelper test, ServerPlayer player, List<Route.Cell> cells) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WalkingLoom.SPOOL));
        move(test, player, RECORD_AT);
        ItemStack spool = player.getMainHandItem();
        player.gameMode.useItem(player, test.getLevel(), spool, InteractionHand.MAIN_HAND);
        walk(test, player, RECORD_AT, cells, 0);
        player.gameMode.useItem(player, test.getLevel(), spool, InteractionHand.MAIN_HAND);
        test.assertValueEqual(spool.get(WalkingLoom.ROUTE), Route.of(cells), "recorded route");
        return spool;
    }

    private static ItemStack weave(GameTestHelper test, ServerPlayer player, ItemStack spool) {
        move(test, player, LOOM.west());
        click(test, player, LOOM, Direction.WEST);
        test.assertTrue(player.containerMenu instanceof LoomMenu, "regular loom opens");
        player.closeContainer();

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.CYAN_BANNER, 2));
        player.setShiftKeyDown(true);
        click(test, player, LOOM, Direction.WEST);
        click(test, player, LOOM, Direction.WEST);
        player.setShiftKeyDown(false);
        test.assertFalse(spool.has(WalkingLoom.ROUTE), "weaving clears route");
        test.assertValueEqual(player.getOffhandItem().getCount(), 1, "weaving consumes one banner");
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(WalkingLoom.BANNER_ITEM)) {
                test.assertValueEqual(stack.get(DataComponents.BASE_COLOR), DyeColor.CYAN, "woven dye");
                return stack;
            }
        }
        throw test.assertionException("Woven banner is missing");
    }

    private static void install(GameTestHelper test, ServerPlayer player, BlockPos pos, Direction facing, ItemStack banner) {
        test.setBlock(pos, WalkingLoom.LOCK.defaultBlockState().setValue(RouteLockBlock.FACING, facing));
        placeBanner(test, player, pos, banner);
    }

    private static void placeBanner(GameTestHelper test, ServerPlayer player, BlockPos lock, ItemStack banner) {
        player.setItemInHand(InteractionHand.MAIN_HAND, banner.copyWithCount(1));
        player.setShiftKeyDown(true);
        click(test, player, lock, Direction.UP);
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        test.assertBlockPresent(WalkingLoom.BANNER, lock.above());
    }

    private static BlockPos begin(GameTestHelper test, ServerPlayer player, BlockPos lock, Direction facing) {
        BlockPos start = lock.relative(facing);
        move(test, player, start);
        click(test, player, lock, facing);
        return start;
    }

    private static void click(GameTestHelper test, ServerPlayer player, BlockPos relative, Direction face) {
        BlockPos pos = test.absolutePos(relative);
        Vec3 hit = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        player.gameMode.useItemOn(player, test.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, face, pos, false));
    }

    private static void walk(GameTestHelper test, ServerPlayer player, BlockPos origin, List<Route.Cell> cells, int turns) {
        cells.forEach(cell -> move(test, player, at(origin, cell.rotate(turns))));
    }

    private static BlockPos at(BlockPos origin, Route.Cell cell) {
        return origin.offset(cell.x(), cell.y(), cell.z());
    }

    private static void move(GameTestHelper test, ServerPlayer player, BlockPos relative) {
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(relative)));
        player.setOnGround(true);
        RouteSessions.tick(player);
    }

    private static void assertPowered(GameTestHelper test, BlockPos lock, boolean expected) {
        test.assertBlockProperty(lock, RouteLockBlock.POWERED, expected);
    }

    private static void remove(GameTestHelper test, ServerPlayer player) {
        RouteSessions.clear(player);
        test.getLevel().getServer().getPlayerList().remove(player);
    }
}

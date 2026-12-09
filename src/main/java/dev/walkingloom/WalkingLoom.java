package dev.walkingloom;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.advancements.criterion.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WalkingLoom implements ModInitializer {
    public static final String ID = "walkingloom";
    static final AttachmentType<String> ACTIVE_ROOM_LOADOUT =
            AttachmentRegistry.createPersistent(id("active_room_loadout"), Codec.STRING);
    static final AttachmentType<Map<String, Integer>> ROOM_HINT_SECONDS = AttachmentRegistry.create(
            id("room_hint_time"), builder -> builder.persistent(RoomHints.CLOCK_CODEC).copyOnDeath()
                    .syncWith(ByteBufCodecs.fromCodec(RoomHints.CLOCK_CODEC), AttachmentSyncPredicate.targetOnly()));
    static final AttachmentType<Map<String, Integer>> ROOM_HINT_PARTIAL_SECONDS =
            AttachmentRegistry.createDefaulted(id("room_hint_partial"), HashMap::new);
    public static final DataComponentType<Route> ROUTE = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("route"),
            DataComponentType.<Route>builder().persistent(Route.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(Route.CODEC)).build());
    public static final DataComponentType<String> RECORDING = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("recording"),
            DataComponentType.<String>builder()
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    static final DataComponentType<List<BlockPos>> JOURNAL_SEALS = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("journal_seals"),
            DataComponentType.<List<BlockPos>>builder()
                    .persistent(BlockPos.CODEC.sizeLimitedListOf(WorkshopPayload.CHAPTERS))
                    .networkSynchronized(ByteBufCodecs.fromCodec(BlockPos.CODEC.sizeLimitedListOf(WorkshopPayload.CHAPTERS)))
                    .build());
    static final DataComponentType<GlobalPos> SELECTED_LOCK = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("selected_lock"),
            DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC).build());
    static final DataComponentType<List<String>> PLAQUE_LINES = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("plaque_lines"),
            DataComponentType.<List<String>>builder().persistent(WorkshopPlaqueEntity.LINES_CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(WorkshopPlaqueEntity.LINES_CODEC)).build());

    public static final RouteLockBlock LOCK = block("route_lock", new RouteLockBlock(
            blockProperties("route_lock").strength(2.0F, 5.0F).sound(SoundType.METAL)));
    public static final RouteLockBlock BOUND_LOCK = block("bound_route_lock", new RouteLockBlock(
            blockProperties("bound_route_lock").strength(2.0F, 5.0F).sound(SoundType.METAL)));
    public static final RouteBannerBlock BANNER = block("route_banner", new RouteBannerBlock(
            blockProperties("route_banner").strength(1.0F).sound(SoundType.WOOD)
                    .noCollision().ignitedByLava()));
    static final ShuttleSealBlock SHUTTLE_SEAL = block("shuttle_seal", new ShuttleSealBlock(
            blockProperties("shuttle_seal").strength(3.0F, 5.0F).sound(SoundType.COPPER)
                    .lightLevel(state -> state.getValue(ShuttleSealBlock.SEALED) ? 12 : 4)));
    static final RouteDoorBlock ROUTE_DOOR = block("route_door", new RouteDoorBlock(
            blockProperties("route_door").strength(5.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));
    static final WorkshopPlaqueBlock BRASS_PLAQUE = block("brass_plaque", new WorkshopPlaqueBlock(
            blockProperties("brass_plaque").strength(1.0F).sound(SoundType.COPPER).noCollision().noOcclusion()));
    static final ShuttleLoomBlock SHUTTLE_LOOM = block("shuttle_loom", new ShuttleLoomBlock(
            blockProperties("shuttle_loom").strength(2.5F).sound(SoundType.WOOD)));
    static final BobbinLampBlock BOBBIN_LAMP = block("bobbin_lamp", new BobbinLampBlock(
            blockProperties("bobbin_lamp").strength(0.8F).lightLevel(state -> 15)
                    .emissiveRendering((state, level, pos) -> true).sound(SoundType.LANTERN)));
    static final Block WOVEN_PANEL = block("woven_panel", new Block(
            blockProperties("woven_panel").strength(1.0F).sound(SoundType.WOOL)));
    static final Block YARN_RACK = block("yarn_rack", new YarnRackBlock(
            blockProperties("yarn_rack").strength(1.0F).sound(SoundType.WOOD).noOcclusion()));
    static final Block START_TILE = block("start_tile", new Block(
            blockProperties("start_tile").strength(1.5F).sound(SoundType.STONE)));
    static final Block CAP_SOCKET = block("cap_socket", new Block(
            blockProperties("cap_socket").strength(2.0F).sound(SoundType.COPPER)));
    static final Block LOOM_BRIDGE = block("loom_bridge", new LoomBridgeBlock(
            blockProperties("loom_bridge").strength(2).sound(SoundType.COPPER).noOcclusion().dynamicShape()));
    static final Block WARP_BOARD = workshopMaterial("warp_board", SoundType.WOOD);
    static final Block TWILL_WALL = workshopMaterial("twill_wall", SoundType.WOOL);
    static final Block SELVEDGE_WALL = workshopMaterial("selvedge_wall", SoundType.WOOL);
    static final Block SHUTTLE_PARQUET = workshopMaterial("shuttle_parquet", SoundType.WOOD);
    static final Block DYE_TILE = workshopMaterial("dye_tile", SoundType.STONE);
    static final Block LOOM_RIB = workshopMaterial("loom_rib", SoundType.WOOD);
    static final Block LINEN_PLASTER = workshopMaterial("linen_plaster", SoundType.STONE);
    static final Block INDIGO_PLASTER = workshopMaterial("indigo_plaster", SoundType.STONE);
    static final Block MADDER_PLASTER = workshopMaterial("madder_plaster", SoundType.STONE);
    public static final BlockEntityType<RouteLockEntity> LOCK_ENTITY =
            blockEntity("route_lock", FabricBlockEntityTypeBuilder.create(RouteLockEntity::new, LOCK, BOUND_LOCK));
    public static final BlockEntityType<RouteBannerEntity> BANNER_ENTITY =
            blockEntity("route_banner", FabricBlockEntityTypeBuilder.create(RouteBannerEntity::new, BANNER));
    static final BlockEntityType<ShuttleSealEntity> SHUTTLE_SEAL_ENTITY =
            blockEntity("shuttle_seal", FabricBlockEntityTypeBuilder.create(ShuttleSealEntity::new, SHUTTLE_SEAL));
    static final BlockEntityType<RouteDoorEntity> ROUTE_DOOR_ENTITY =
            blockEntity("route_door", FabricBlockEntityTypeBuilder.create(RouteDoorEntity::new, ROUTE_DOOR));
    public static final BlockEntityType<WorkshopPlaqueEntity> PLAQUE_ENTITY =
            blockEntity("brass_plaque", FabricBlockEntityTypeBuilder.create(WorkshopPlaqueEntity::new, BRASS_PLAQUE));
    public static final Item SPOOL = item("route_spool", new RouteSpoolItem(itemProperties("route_spool").stacksTo(1)));
    public static final Item LOCK_ITEM = item("route_lock", new BlockItem(LOCK, itemProperties("route_lock").useBlockDescriptionPrefix()));
    public static final Item BOUND_LOCK_ITEM = item("bound_route_lock", new BoundRouteLockItem(BOUND_LOCK,
            itemProperties("bound_route_lock").useBlockDescriptionPrefix()));
    public static final Item BANNER_ITEM = item("route_banner", new RouteBannerItem(BANNER,
            itemProperties("route_banner").useBlockDescriptionPrefix().stacksTo(16)));
    static final Item WORKSHOP_SPOOL = item("keeper_spool",
            new RouteSpoolItem(itemProperties("keeper_spool").stacksTo(1)));
    static final Item JOURNAL = item("keeper_journal",
            new WorkshopJournalItem(itemProperties("keeper_journal").stacksTo(1)));
    static final Item LENS = item("survey_lens",
            new SurveyLensItem(itemProperties("survey_lens").stacksTo(1)));
    static final Item SHEARS = item("selvedge_shears", new ShearsItem(itemProperties("selvedge_shears")
            .durability(238).component(DataComponents.TOOL, ShearsItem.createToolProperties())));
    static final Item SEAL_ITEM = item("shuttle_seal", new BlockItem(SHUTTLE_SEAL,
            itemProperties("shuttle_seal").useBlockDescriptionPrefix()));
    static final Item ROUTE_DOOR_ITEM = item("route_door", new DoubleHighBlockItem(ROUTE_DOOR,
            itemProperties("route_door").useBlockDescriptionPrefix()));
    static final Item BRASS_PLAQUE_ITEM = blockItem("brass_plaque", BRASS_PLAQUE);
    static final Item SHUTTLE_LOOM_ITEM = blockItem("shuttle_loom", SHUTTLE_LOOM);
    static final Item BOBBIN_LAMP_ITEM = blockItem("bobbin_lamp", BOBBIN_LAMP);
    static final Item WOVEN_PANEL_ITEM = blockItem("woven_panel", WOVEN_PANEL);
    static final Item YARN_RACK_ITEM = blockItem("yarn_rack", YARN_RACK);
    static final Item START_TILE_ITEM = blockItem("start_tile", START_TILE);
    static final Item CAP_SOCKET_ITEM = blockItem("cap_socket", CAP_SOCKET);
    static final Item REVERSE_BOBBIN = item("reverse_bobbin", new Item(itemProperties("reverse_bobbin").stacksTo(1)));
    static final List<Item> MILL_BLOCK_ITEMS = List.of(blockItem("loom_bridge", LOOM_BRIDGE),
            blockItem("warp_board", WARP_BOARD), blockItem("twill_wall", TWILL_WALL),
            blockItem("selvedge_wall", SELVEDGE_WALL), blockItem("shuttle_parquet", SHUTTLE_PARQUET),
            blockItem("dye_tile", DYE_TILE), blockItem("loom_rib", LOOM_RIB),
            blockItem("linen_plaster", LINEN_PLASTER), blockItem("indigo_plaster", INDIGO_PLASTER),
            blockItem("madder_plaster", MADDER_PLASTER));

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(RouteViewerPayload.TYPE, RouteViewerPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(WorkshopPayload.TYPE, WorkshopPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(JournalPayload.TYPE, JournalPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PlaquePayload.TYPE, PlaquePayload.CODEC);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(entries -> {
            entries.accept(LOCK_ITEM);
            entries.accept(BOUND_LOCK_ITEM);
            entries.accept(SEAL_ITEM);
            entries.accept(ROUTE_DOOR_ITEM);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(SPOOL);
            entries.accept(WORKSHOP_SPOOL);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(JOURNAL);
            entries.accept(LENS);
            entries.accept(SHEARS);
            entries.accept(REVERSE_BOBBIN);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(BRASS_PLAQUE_ITEM);
            entries.accept(SHUTTLE_LOOM_ITEM);
            entries.accept(BOBBIN_LAMP_ITEM);
            entries.accept(WOVEN_PANEL_ITEM);
            entries.accept(YARN_RACK_ITEM);
            entries.accept(START_TILE_ITEM);
            entries.accept(CAP_SOCKET_ITEM);
            MILL_BLOCK_ITEMS.forEach(entries::accept);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(RouteSessions::tick));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RouteSessions.clear(handler.player));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                RouteSessions.interrupt(player);
            }
        });

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            ItemStack spool = player.getMainHandItem();
            if (spool.is(REVERSE_BOBBIN) && level.getBlockEntity(hit.getBlockPos()) instanceof RouteBannerEntity banner) {
                if (player instanceof ServerPlayer serverPlayer && banner.route() != null) {
                    var reversed = banner.route().reversed();
                    if (reversed.isPresent()) {
                        banner.replaceRoute(reversed.get());
                        level.playSound(null, hit.getBlockPos(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 0.9F);
                        feedback(serverPlayer, "reverse.done");
                    } else {
                        feedback(serverPlayer, "reverse.bounds");
                    }
                }
                return InteractionResult.SUCCESS;
            }
            if (spool.is(LENS)) {
                return SurveyLensItem.interact(level, hit.getBlockPos(), player, spool);
            }
            var clicked = level.getBlockState(hit.getBlockPos());
            if (!player.isShiftKeyDown() || !(clicked.is(Blocks.LOOM) || clicked.is(SHUTTLE_LOOM))) {
                return InteractionResult.PASS;
            }
            Route route = spool.get(ROUTE);
            if (!(spool.getItem() instanceof RouteSpoolItem) || route == null) {
                return InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            ItemStack blank = player.getOffhandItem();
            if (!(blank.getItem() instanceof BannerItem banner)
                    || !BuiltInRegistries.ITEM.getKey(banner).getNamespace().equals("minecraft")
                    || !blank.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers().isEmpty()) {
                feedback(serverPlayer, "weave.banner");
                return InteractionResult.SUCCESS_SERVER;
            }
            ItemStack output = new ItemStack(BANNER_ITEM);
            output.set(DataComponents.BASE_COLOR, banner.getColor());
            output.set(ROUTE, route);
            if (spool.is(WORKSHOP_SPOOL)) {
                output.set(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(List.of(BlockPredicate.Builder.block()
                        .of(level.registryAccess().lookupOrThrow(Registries.BLOCK), BOUND_LOCK).build())));
            }
            blank.shrink(1);
            spool.remove(ROUTE);
            var inventory = player.getInventory();
            if (inventory.getFreeSlot() < 0 && inventory.getSlotWithRemainingSpace(output) < 0) {
                Block.popResource(level, hit.getBlockPos().above(), output);
            } else {
                inventory.add(output);
            }
            level.playSound(null, hit.getBlockPos(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F);
            feedback(serverPlayer, "weave.done", route.size());
            return InteractionResult.SUCCESS_SERVER;
        });
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    public static boolean isRouteLock(BlockState state) {
        return state.getBlock() instanceof RouteLockBlock;
    }

    static void feedback(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.walkingloom." + key, args), true);
    }

    private static BlockBehaviour.Properties blockProperties(String name) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name)));
    }

    private static Item.Properties itemProperties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    private static <T extends Block> T block(String name, T value) {
        return Registry.register(BuiltInRegistries.BLOCK, id(name), value);
    }

    private static <T extends BlockEntity> BlockEntityType<T> blockEntity(String name, FabricBlockEntityTypeBuilder<T> builder) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(name), builder.build(null));
    }

    private static Item item(String name, Item value) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), value);
    }

    private static Item blockItem(String name, Block block) {
        return item(name, new BlockItem(block, itemProperties(name).useBlockDescriptionPrefix()));
    }

    private static Block workshopMaterial(String name, SoundType sound) {
        return block(name, new Block(blockProperties(name).strength(1.7F).sound(sound)));
    }
}

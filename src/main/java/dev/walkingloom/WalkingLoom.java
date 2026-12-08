package dev.walkingloom;

import net.fabricmc.api.ModInitializer;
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

import java.util.List;

public final class WalkingLoom implements ModInitializer {
    public static final String ID = "walkingloom";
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
    public static final BlockEntityType<RouteLockEntity> LOCK_ENTITY =
            blockEntity("route_lock", FabricBlockEntityTypeBuilder.create(RouteLockEntity::new, LOCK, BOUND_LOCK));
    public static final BlockEntityType<RouteBannerEntity> BANNER_ENTITY =
            blockEntity("route_banner", FabricBlockEntityTypeBuilder.create(RouteBannerEntity::new, BANNER));
    static final BlockEntityType<ShuttleSealEntity> SHUTTLE_SEAL_ENTITY =
            blockEntity("shuttle_seal", FabricBlockEntityTypeBuilder.create(ShuttleSealEntity::new, SHUTTLE_SEAL));
    static final BlockEntityType<RouteDoorEntity> ROUTE_DOOR_ENTITY =
            blockEntity("route_door", FabricBlockEntityTypeBuilder.create(RouteDoorEntity::new, ROUTE_DOOR));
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

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(RouteViewerPayload.TYPE, RouteViewerPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(WorkshopPayload.TYPE, WorkshopPayload.CODEC);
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
            if (spool.is(LENS)) {
                return SurveyLensItem.interact(level, hit.getBlockPos(), player, spool);
            }
            if (!player.isShiftKeyDown() || !level.getBlockState(hit.getBlockPos()).is(Blocks.LOOM)) {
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
}

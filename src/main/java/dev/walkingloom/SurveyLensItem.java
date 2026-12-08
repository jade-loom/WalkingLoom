package dev.walkingloom;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.function.Consumer;

final class SurveyLensItem extends Item {
    SurveyLensItem(Properties properties) {
        super(properties);
    }

    static InteractionResult interact(Level level, BlockPos clicked, Player player, ItemStack lens) {
        var clickedState = level.getBlockState(clicked);
        BlockPos lockPos = clickedState.is(WalkingLoom.BANNER) ? clicked.below() : clicked;
        if (player.isShiftKeyDown()) {
            if (WalkingLoom.isRouteLock(level.getBlockState(lockPos))) {
                if (player instanceof ServerPlayer serverPlayer) {
                    lens.set(WalkingLoom.SELECTED_LOCK, GlobalPos.of(level.dimension(), lockPos));
                    WalkingLoom.feedback(serverPlayer, "door.selected");
                }
                return InteractionResult.SUCCESS;
            }
            if (clickedState.is(WalkingLoom.ROUTE_DOOR)) {
                if (player instanceof ServerPlayer serverPlayer) {
                    BlockPos lower = clickedState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? clicked : clicked.below();
                    pair(level, lower, serverPlayer, lens);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return inspect(level, lockPos, player);
    }

    private static void pair(Level level, BlockPos pos, ServerPlayer player, ItemStack lens) {
        GlobalPos target = lens.get(WalkingLoom.SELECTED_LOCK);
        if (!player.getAbilities().mayBuild) {
            WalkingLoom.feedback(player, "door.cannot_link");
        } else if (target == null) {
            WalkingLoom.feedback(player, "door.select_first");
        } else if (!target.dimension().equals(level.dimension())
                || pos.distSqr(target.pos()) > RouteDoorEntity.LINK_RANGE * RouteDoorEntity.LINK_RANGE) {
            WalkingLoom.feedback(player, "door.out_of_range", RouteDoorEntity.LINK_RANGE);
        } else if (!level.hasChunkAt(target.pos()) || !WalkingLoom.isRouteLock(level.getBlockState(target.pos()))) {
            WalkingLoom.feedback(player, "door.missing_lock");
        } else if (level.getBlockEntity(pos) instanceof RouteDoorEntity door) {
            door.link(target.pos(), false);
            WalkingLoom.feedback(player, "door.linked");
        }
    }

    private static InteractionResult inspect(Level level, BlockPos pos, Player player) {
        if (!level.getBlockState(pos).is(WalkingLoom.BOUND_LOCK)) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        Route reference = level.getBlockEntity(pos) instanceof RouteLockEntity lock ? lock.boundRoute() : null;
        Route installed = level.getBlockEntity(pos.above()) instanceof RouteBannerEntity banner ? banner.route() : null;
        int value = reference == null ? -2 : -1;
        int total = 0;
        if (reference != null && installed != null) {
            value = reference.matchingMoves(installed);
            total = Math.max(reference.size(), installed.size());
        }
        ServerPlayNetworking.send(serverPlayer, new WorkshopPayload(WorkshopPayload.GAUGE, value, total));
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.walkingloom.lens.link"));
        GlobalPos selected = stack.get(WalkingLoom.SELECTED_LOCK);
        if (selected != null) {
            BlockPos pos = selected.pos();
            lines.accept(Component.translatable("tooltip.walkingloom.lens.selected",
                    pos.getX(), pos.getY(), pos.getZ()));
        }
    }
}

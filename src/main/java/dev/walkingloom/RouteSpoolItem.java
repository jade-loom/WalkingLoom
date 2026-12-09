package dev.walkingloom;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

final class RouteSpoolItem extends Item {
    RouteSpoolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            RouteSessions.useSpool(serverPlayer, player.getItemInHand(hand));
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (entity instanceof ServerPlayer player && stack.has(WalkingLoom.RECORDING)
                && !RouteSessions.ownsRecording(player, stack)) {
            stack.remove(WalkingLoom.RECORDING);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        if (stack.is(WalkingLoom.WORKSHOP_SPOOL)) {
            lines.accept(Component.translatable("tooltip.walkingloom.keeper_spool.adventure"));
            lines.accept(Component.translatable("tooltip.walkingloom.keeper_spool.lock"));
        }
        Route route = stack.get(WalkingLoom.ROUTE);
        if (route != null) {
            lines.accept(Component.translatable("tooltip.walkingloom.spool.recorded", route.size()));
        } else {
            lines.accept(Component.translatable(stack.has(WalkingLoom.RECORDING)
                    ? "tooltip.walkingloom.spool.recording" : "tooltip.walkingloom.spool.empty"));
        }
    }
}

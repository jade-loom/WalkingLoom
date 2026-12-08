package dev.walkingloom;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

final class RouteBannerItem extends BlockItem {
    RouteBannerItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        Route route = stack.get(WalkingLoom.ROUTE);
        if (route != null) {
            lines.accept(Component.translatable("tooltip.walkingloom.banner.moves", route.size()));
        }
    }
}

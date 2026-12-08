package dev.walkingloom;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

final class BoundRouteLockItem extends BlockItem {
    BoundRouteLockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        Route reference = stack.get(WalkingLoom.ROUTE);
        if (reference == null) {
            lines.accept(Component.translatable("tooltip.walkingloom.bound_lock.unpaired"));
        } else {
            lines.accept(Component.translatable("tooltip.walkingloom.bound_lock.paired", reference.size()));
        }
    }
}

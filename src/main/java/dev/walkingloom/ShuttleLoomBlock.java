package dev.walkingloom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.state.BlockState;

final class ShuttleLoomBlock extends LoomBlock {
    private static final MapCodec<LoomBlock> CODEC = simpleCodec(ShuttleLoomBlock::new);
    private static final DustParticleOptions THREAD = new DustParticleOptions(0x9fe0c8, 0.64F);

    ShuttleLoomBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<LoomBlock> codec() {
        return CODEC;
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        var access = ContainerLevelAccess.create(level, pos);
        return new SimpleMenuProvider((id, inventory, player) -> new LoomMenu(id, inventory, access) {
            @Override
            public boolean stillValid(Player player) {
                return stillValid(access, player, ShuttleLoomBlock.this);
            }
        }, Component.translatable("block.walkingloom.shuttle_loom"));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(7) == 0) {
            level.addParticle(THREAD, pos.getX() + 0.32 + random.nextDouble() * 0.36, pos.getY() + 1.06,
                    pos.getZ() + 0.32 + random.nextDouble() * 0.36, 0, 0.024, 0);
        }
    }
}

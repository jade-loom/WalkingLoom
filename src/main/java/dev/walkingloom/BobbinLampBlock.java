package dev.walkingloom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class BobbinLampBlock extends Block {
    private static final MapCodec<BobbinLampBlock> CODEC = simpleCodec(BobbinLampBlock::new);
    private static final DustParticleOptions MOTE = new DustParticleOptions(0xffcc79, 0.48F);

    BobbinLampBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BobbinLampBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(14) == 0 && level.isEmptyBlock(pos.below())) {
            level.addParticle(MOTE, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() - 0.03, pos.getZ() + 0.3 + random.nextDouble() * 0.4,
                    0, -0.02, 0);
        }
    }
}

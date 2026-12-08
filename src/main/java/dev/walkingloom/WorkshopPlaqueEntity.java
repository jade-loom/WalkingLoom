package dev.walkingloom;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

public final class WorkshopPlaqueEntity extends BlockEntity {
    static final Codec<List<String>> LINES_CODEC = Codec.string(0, 80).sizeLimitedListOf(4);
    private List<String> lines = List.of();

    WorkshopPlaqueEntity(BlockPos pos, BlockState state) {
        super(WalkingLoom.PLAQUE_ENTITY, pos, state);
    }

    public List<String> lines() {
        return lines;
    }

    void inscribe(List<String> labels) {
        lines = List.copyOf(labels);
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lines = input.read("inscription", LINES_CODEC).orElse(List.of());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("inscription", LINES_CODEC, lines);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var engraved = components.get(WalkingLoom.PLAQUE_LINES);
        var name = components.get(DataComponents.CUSTOM_NAME);
        lines = engraved != null ? List.copyOf(engraved) : name == null ? List.of() : List.of(name.getString(80));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (!lines.isEmpty()) {
            builder.set(WalkingLoom.PLAQUE_LINES, lines);
        }
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("inscription");
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}

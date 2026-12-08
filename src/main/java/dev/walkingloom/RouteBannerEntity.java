package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class RouteBannerEntity extends BlockEntity {
    private DyeColor color = DyeColor.WHITE;
    private @Nullable Route route;

    RouteBannerEntity(BlockPos pos, BlockState state) {
        super(WalkingLoom.BANNER_ENTITY, pos, state);
    }

    public DyeColor color() {
        return color;
    }

    public @Nullable Route route() {
        return route;
    }

    void replaceRoute(Route route) {
        this.route = route;
        setChanged();
        if (level != null) {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("color", DyeColor.CODEC, color);
        output.storeNullable("route", Route.CODEC, route);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        color = input.read("color", DyeColor.CODEC).orElse(DyeColor.WHITE);
        route = input.read("route", Route.CODEC).orElse(null);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        color = components.getOrDefault(DataComponents.BASE_COLOR, DyeColor.WHITE);
        route = components.get(WalkingLoom.ROUTE);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(DataComponents.BASE_COLOR, color);
        builder.set(WalkingLoom.ROUTE, route);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        output.discard("color");
        output.discard("route");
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

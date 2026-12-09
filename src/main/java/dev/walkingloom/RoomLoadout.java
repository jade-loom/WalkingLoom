package dev.walkingloom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.List;
import java.util.Optional;

record RoomLoadout(List<BlockPos> journalSeals, List<List<ItemStack>> kits, Optional<Integer> secondKitNorthOf) {
    static final Codec<RoomLoadout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.sizeLimitedListOf(WorkshopPayload.CHAPTERS).fieldOf("journal_seals").forGetter(RoomLoadout::journalSeals),
            ItemStack.CODEC.sizeLimitedListOf(8).sizeLimitedListOf(4).fieldOf("kits").forGetter(RoomLoadout::kits),
            Codec.INT.optionalFieldOf("second_kit_north_of").forGetter(RoomLoadout::secondKitNorthOf)
    ).apply(instance, RoomLoadout::new));

    RoomLoadout(List<BlockPos> journalSeals, List<List<ItemStack>> kits) {
        this(journalSeals, kits, Optional.empty());
    }

    RoomLoadout {
        journalSeals = List.copyOf(journalSeals);
        kits = kits.stream().map(kit -> kit.stream().map(ItemStack::copy).toList()).toList();
    }

    void equip(ServerPlayer player, String room, int kit) {
        if (secondKitNorthOf.isPresent() && player.getBlockZ() < secondKitNorthOf.get()) {
            kit = 1;
            room += "/checkpoint";
        }
        if (kit >= kits.size() || player.gameMode.getGameModeForPlayer() != GameType.ADVENTURE
                || room.equals(player.getAttached(WalkingLoom.ACTIVE_ROOM_LOADOUT))) {
            return;
        }
        var inventory = player.getInventory();
        ItemStack journal = player.containerMenu.getCarried();
        if (!journal.is(WalkingLoom.JOURNAL)) {
            journal = ItemStack.EMPTY;
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).is(WalkingLoom.JOURNAL)) {
                    journal = inventory.getItem(slot);
                    break;
                }
            }
        }
        journal = journal.isEmpty() ? new ItemStack(WalkingLoom.JOURNAL) : journal.copy();
        journal.set(WalkingLoom.JOURNAL_SEALS, journalSeals);
        RouteSessions.interrupt(player);
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        inventory.clearContent();
        inventory.setItem(0, journal);
        int slot = 1;
        for (ItemStack supply : kits.get(kit)) {
            inventory.setItem(slot++, supply.copy());
        }
        inventory.setChanged();
        player.setAttached(WalkingLoom.ACTIVE_ROOM_LOADOUT, room);
    }
}

package dev.walkingloom;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RoomHints {
    public static final List<Integer> UNLOCK_SECONDS = List.of(30, 75, 150);
    private static final int TICKS_PER_SECOND = 20;
    static final Codec<Map<String, Integer>> CLOCK_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);

    private RoomHints() {}

    public static int seconds(Player player, BlockPos seal) {
        return seconds(player, seal, 0);
    }

    public static int seconds(Player player, BlockPos seal, int practice) {
        return player.getAttachedOrElse(WalkingLoom.ROOM_HINT_SECONDS, Map.of())
                .getOrDefault(key(player.level(), seal, practice), 0);
    }

    public static int practiceSection(Player player, BlockPos firstSeal) {
        if (!inside(player.blockPosition(), firstSeal, 49)) {
            return 0;
        }
        int distance = player.getBlockZ() - firstSeal.getZ();
        if (distance <= 16) {
            return 0;
        }
        // The first practice gate also distinguishes the extended workshop from older saves.
        BlockPos firstGate = firstSeal.offset(1, 0, 38);
        if (!player.level().getBlockState(firstGate).is(WalkingLoom.ROUTE_DOOR)) {
            return 0;
        }
        if (distance >= 39) {
            return 1;
        }
        if (distance >= 24) {
            return 2;
        }
        return 3;
    }

    public static boolean inRoom(Player player, BlockPos seal) {
        return inside(player.blockPosition(), seal, 15) && player.level().hasChunkAt(seal)
                && player.level().getBlockState(seal).is(WalkingLoom.SHUTTLE_SEAL);
    }

    static void tick(ServerLevel level, BlockPos seal, int chapter, @Nullable RoomLoadout loadout) {
        if (chapter < 1 || chapter > WorkshopPayload.CHAPTERS) {
            return;
        }
        for (var player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            int practice = chapter == 1 ? practiceSection(player, seal) : 0;
            if (practice == 0 && !inside(player.blockPosition(), seal, 15)) {
                continue;
            }
            String key = key(level, seal, practice);
            if (loadout != null) {
                loadout.equip(player, key, practice);
            }
            Map<String, Integer> progress = player.getAttachedOrElse(WalkingLoom.ROOM_HINT_SECONDS, Map.of());
            int seconds = progress.getOrDefault(key, 0);
            if (seconds >= UNLOCK_SECONDS.getLast()) {
                continue;
            }
            var partialSeconds = player.getAttachedOrCreate(WalkingLoom.ROOM_HINT_PARTIAL_SECONDS);
            if (partialSeconds.merge(key, 1, Integer::sum) == TICKS_PER_SECOND) {
                partialSeconds.remove(key);
                var updated = new HashMap<>(progress);
                updated.put(key, seconds + 1);
                player.setAttached(WalkingLoom.ROOM_HINT_SECONDS, Map.copyOf(updated));
            }
        }
    }

    private static boolean inside(BlockPos player, BlockPos seal, int depth) {
        int x = player.getX() - seal.getX();
        int y = player.getY() - seal.getY();
        int z = player.getZ() - seal.getZ();
        return x >= -6 && x <= 8 && y >= -1 && y <= 5 && z >= 1 && z <= depth;
    }

    private static String key(Level level, BlockPos seal, int practice) {
        String room = level.dimension().identifier() + "/" + seal.asLong();
        return practice == 0 ? room : room + "/practice/" + practice;
    }
}

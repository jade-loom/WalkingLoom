package dev.walkingloom;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RoomHints {
    public static final List<Integer> UNLOCK_SECONDS = List.of(30, 75, 150);
    private static final int TICKS_PER_SECOND = 20;
    static final Codec<Map<String, Integer>> CLOCK_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);

    private RoomHints() {}

    public static int seconds(Player player, BlockPos seal) {
        return player.getAttachedOrElse(WalkingLoom.ROOM_HINT_SECONDS, Map.of()).getOrDefault(key(player.level(), seal), 0);
    }

    static void tick(ServerLevel level, BlockPos seal, int chapter) {
        if (chapter < 1 || chapter > WorkshopPayload.CHAPTERS) {
            return;
        }
        String key = key(level, seal);
        for (var player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || !inside(player.blockPosition(), seal, chapter)) {
                continue;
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

    private static boolean inside(BlockPos player, BlockPos seal, int chapter) {
        // The seal sits beside the north exit. The first room also includes the practice workshop.
        int x = player.getX() - seal.getX();
        int y = player.getY() - seal.getY();
        int z = player.getZ() - seal.getZ();
        return x >= -6 && x <= 8 && y >= -1 && y <= 5 && z >= 1 && z <= (chapter == 1 ? 49 : 15);
    }

    private static String key(Level level, BlockPos seal) {
        return level.dimension().identifier() + "/" + seal.asLong();
    }
}

package dev.walkingloom;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LockTestMapUpgrade implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("walkingloom-test");

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("walkingloom.test.upgradeLockTestMaps")) {
            return;
        }
        ServerTickEvents.END_WORLD_TICK.register(new ServerTickEvents.EndWorldTick() {
            private int ticksWithPlayer;

            @Override
            public void onEndTick(net.minecraft.server.level.ServerLevel level) {
                if (level.dimension() != Level.OVERWORLD || level.players().isEmpty()
                        || !LockTestWorld.WORLD_NAME.equals(level.getServer().getWorldData().getLevelName())
                        || ++ticksWithPlayer != 20) {
                    return;
                }
                try {
                    if (LockTestWorld.installWallGuides(level)) {
                        LOGGER.info("Installed three 256×256 lock guides");
                    } else {
                        LOGGER.info("The lock guides are already at 256×256");
                    }
                } catch (IllegalStateException exception) {
                    LOGGER.error("The guide wall could not be upgraded", exception);
                }
            }
        });
    }
}

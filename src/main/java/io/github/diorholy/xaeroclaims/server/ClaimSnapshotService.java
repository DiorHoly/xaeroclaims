package io.github.diorholy.xaeroclaims.server;

import io.github.diorholy.xaeroclaims.common.ClaimSnapshot;
import io.github.diorholy.xaeroclaims.network.NetworkHandler;
import java.util.Arrays;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClaimSnapshotService {
    private static final Logger LOGGER = LoggerFactory.getLogger("xaeroclaims");
    private static final int FIRST_SCAN_TICK = 20;
    private static final int REFRESH_INTERVAL_TICKS = 100;

    private static int tickCounter;
    private static byte[] lastPayload;
    private static ClaimScanner scanner = new ClaimScanner();

    private ClaimSnapshotService() {
    }

    public static void onServerStarted() {
        tickCounter = 0;
        lastPayload = null;
        scanner = new ClaimScanner();
    }

    public static void onServerStopped() {
        tickCounter = 0;
        lastPayload = null;
        scanner = new ClaimScanner();
    }

    public static void onTick(MinecraftServer server) {
        tickCounter++;
        if (tickCounter == FIRST_SCAN_TICK || tickCounter % REFRESH_INTERVAL_TICKS == 0) {
            refresh(server);
        }
    }

    public static void onPlayerLogin(ServerPlayer player) {
        byte[] payload = lastPayload;
        if (payload != null) {
            try {
                NetworkHandler.sendSnapshot(player, payload);
            } catch (RuntimeException e) {
                LOGGER.warn("Unable to send claim snapshot to {}", player.getScoreboardName(), e);
            }
        }
    }

    private static void refresh(MinecraftServer server) {
        try {
            ClaimSnapshot snapshot = scanner.scan(server);
            byte[] payload = snapshot.encode();
            if (Arrays.equals(payload, lastPayload)) {
                return;
            }
            lastPayload = payload;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                try {
                    NetworkHandler.sendSnapshot(player, payload);
                } catch (RuntimeException e) {
                    LOGGER.warn("Unable to send claim snapshot to {}", player.getScoreboardName(), e);
                }
            }
        } catch (RuntimeException e) {
            LOGGER.error("Failed to refresh MineColonies claim snapshot", e);
        }
    }
}

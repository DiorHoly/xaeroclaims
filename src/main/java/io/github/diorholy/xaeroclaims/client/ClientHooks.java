package io.github.diorholy.xaeroclaims.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.map.MapProcessor;
import xaero.map.WorldMapSession;
import xaero.map.world.MapWorld;

public final class ClientHooks {
    private static final Logger LOGGER = LoggerFactory.getLogger("xaeroclaims");

    private ClientHooks() {
    }

    public static void refreshMapCaches() {
        try {
            WorldMapSession session = WorldMapSession.getCurrentSession();
            if (session == null) {
                return;
            }
            MapProcessor processor = session.getMapProcessor();
            if (processor == null) {
                return;
            }
            MapWorld world = processor.getMapWorld();
            if (world != null) {
                world.clearAllCachedHighlightHashes();
            }
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Unable to refresh Xaero map highlight cache", e);
        }
    }
}

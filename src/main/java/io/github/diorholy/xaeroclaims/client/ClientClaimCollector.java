package io.github.diorholy.xaeroclaims.client;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.IColonyTagCapability;
import com.minecolonies.api.colony.IColonyView;
import io.github.diorholy.xaeroclaims.common.ClaimSnapshot;
import io.github.diorholy.xaeroclaims.common.ColonyMeta;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Builds a session-long claim view from MineColonies's own client-side chunk capabilities.
 * MineColonies already syncs claim capabilities for chunks around the player and whenever a
 * claim changes, so this works on servers where xaeroclaims itself is not installed.
 */
final class ClientClaimCollector {
    private static final Logger LOGGER = LoggerFactory.getLogger("xaeroclaims");
    private static final int SCAN_INTERVAL_TICKS = 10;
    private static final Map<ResourceKey<Level>, Map<Long, int[]>> CLAIMS = new HashMap<>();
    private static int ticksSinceScan;
    private static byte[] lastPublished;

    private ClientClaimCollector() {
    }

    static void onChunkUpdated(LevelChunk chunk) {
        if (chunk == null || !(chunk.getLevel() instanceof ClientLevel level)) {
            return;
        }
        updateChunk(level.dimension(), chunk.getPos().x, chunk.getPos().z, readClaimIds(chunk));
        publish(level);
    }

    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.player.level() != level) {
            return;
        }
        if (++ticksSinceScan < SCAN_INTERVAL_TICKS) {
            return;
        }
        ticksSinceScan = 0;
        scan(minecraft, level);
        publish(level);
    }

    static void reset() {
        CLAIMS.clear();
        ticksSinceScan = 0;
        lastPublished = null;
    }

    private static void scan(Minecraft minecraft, ClientLevel level) {
        ClientChunkCache source = level.getChunkSource();
        int radius = Math.max(8, Math.min(32, minecraft.options.getEffectiveRenderDistance() + 2));
        ChunkPos center = minecraft.player.chunkPosition();
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int chunkX = center.x + dx;
                int chunkZ = center.z + dz;
                LevelChunk chunk = source.getChunkNow(chunkX, chunkZ);
                if (chunk != null) {
                    updateChunk(level.dimension(), chunkX, chunkZ, readClaimIds(chunk));
                }
            }
        }
    }

    private static boolean updateChunk(ResourceKey<Level> dimension, int chunkX, int chunkZ, int[] ids) {
        long key = ChunkPos.asLong(chunkX, chunkZ);
        Map<Long, int[]> dimensionClaims = CLAIMS.computeIfAbsent(dimension, ignored -> new HashMap<>());
        if (ids == null || ids.length == 0) {
            boolean removed = dimensionClaims.remove(key) != null;
            if (dimensionClaims.isEmpty()) {
                CLAIMS.remove(dimension);
            }
            return removed;
        }
        int[] previous = dimensionClaims.put(key, ids);
        return !Arrays.equals(previous, ids);
    }

    private static int[] readClaimIds(LevelChunk chunk) {
        try {
            IColonyTagCapability capability = chunk
                    .getCapability(IColony.CLOSE_COLONY_CAP, null)
                    .resolve()
                    .orElse(null);
            if (capability == null) {
                return null;
            }
            TreeSet<Integer> ids = new TreeSet<>();
            int owner = capability.getOwningColony();
            if (owner > 0) {
                ids.add(owner);
            }
            List<Integer> staticClaims = capability.getStaticClaimColonies();
            if (staticClaims != null) {
                for (Integer id : staticClaims) {
                    if (id != null && id > 0) {
                        ids.add(id);
                    }
                }
            }
            Map<Integer, Set<BlockPos>> buildingClaims = capability.getAllClaimingBuildings();
            if (buildingClaims != null) {
                for (Integer id : buildingClaims.keySet()) {
                    if (id != null && id > 0) {
                        ids.add(id);
                    }
                }
            }
            if (ids.isEmpty()) {
                return null;
            }
            int[] result = new int[ids.size()];
            int index = 0;
            for (int id : ids) {
                result[index++] = id;
            }
            return result;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static void publish(ClientLevel level) {
        Map<ResourceKey<Level>, Map<Long, int[]>> claimsCopy = new HashMap<>();
        Map<Integer, ColonyMeta> colonies = new HashMap<>();
        int totalChunks = 0;
        for (Map.Entry<ResourceKey<Level>, Map<Long, int[]>> dimensionEntry : CLAIMS.entrySet()) {
            if (dimensionEntry.getValue().isEmpty()) {
                continue;
            }
            Map<Long, int[]> copy = new HashMap<>();
            for (Map.Entry<Long, int[]> chunkEntry : dimensionEntry.getValue().entrySet()) {
                int[] ids = chunkEntry.getValue().clone();
                copy.put(chunkEntry.getKey(), ids);
                totalChunks++;
                for (int id : ids) {
                    if (!colonies.containsKey(id)) {
                        colonies.put(id, loadColonyMeta(dimensionEntry.getKey(), id));
                    }
                }
            }
            claimsCopy.put(dimensionEntry.getKey(), copy);
        }
        ClaimSnapshot next = ClaimSnapshot.from(claimsCopy, colonies);
        byte[] encoded = next.encode();
        if (lastPublished != null && Arrays.equals(lastPublished, encoded)) {
            return;
        }
        lastPublished = encoded;
        ClientClaimData.updateLocalSnapshot(next);
        LOGGER.info("Updated client-side MineColonies claim view: {} claimed chunks, {} colonies",
                totalChunks, colonies.size());
    }

    private static ColonyMeta loadColonyMeta(ResourceKey<Level> dimension, int id) {
        String name = null;
        int color = ClaimSnapshot.fallbackColor(id);
        try {
            IColonyManager manager = IColonyManager.getInstance();
            IColonyView view = manager == null ? null : manager.getColonyView(id, dimension);
            if (view != null) {
                name = view.getName();
                ChatFormatting formatting = view.getTeamColonyColor();
                Integer rgb = formatting == null ? null : formatting.getColor();
                if (rgb != null) {
                    color = rgb & 0xFFFFFF;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            LOGGER.debug("Using fallback metadata for colony {}", id, e);
        }
        return new ColonyMeta(id, name, color);
    }
}

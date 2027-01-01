package io.github.diorholy.xaeroclaims.server;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.IColonyTagCapability;
import com.minecolonies.api.colony.IChunkmanagerCapability;
import com.minecolonies.api.util.ChunkLoadStorage;
import com.minecolonies.core.MineColonies;
import io.github.diorholy.xaeroclaims.common.ClaimSnapshot;
import io.github.diorholy.xaeroclaims.common.ColonyMeta;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Builds a complete claim snapshot from saved region files, applies MineColonies' pending chunk
 * storage, and finally lets currently loaded chunks override everything (they are authoritative).
 */
public final class ClaimScanner {
    private static final Logger LOGGER = LoggerFactory.getLogger("xaeroclaims");
    private static final Pattern REGION_FILE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final String FORGE_CAPS_KEY = "ForgeCaps";
    private static final String CLOSE_COLONY_CAP_KEY = "minecolonies:closecolony";

    private Map<Path, CachedRegion> cache = new HashMap<>();

    public ClaimSnapshot scan(MinecraftServer server) {
        Path worldRoot = server.getWorldPath(LevelResource.ROOT);
        Map<ResourceKey<Level>, Map<Long, int[]>> allClaims = new LinkedHashMap<>();
        Map<Path, CachedRegion> nextCache = new HashMap<>();

        for (ServerLevel level : server.getAllLevels()) {
            ResourceKey<Level> dimension = level.dimension();
            Path regionDir = DimensionType.getStorageFolder(dimension, worldRoot).resolve("region");
            Map<Long, int[]> dimensionClaims = new HashMap<>();
            scanRegionFiles(regionDir, dimensionClaims, nextCache);
            applyPendingStorage(level, dimensionClaims);
            applyLoadedChunks(server, level, dimensionClaims);
            allClaims.put(dimension, dimensionClaims);
        }
        cache = nextCache;

        Map<Integer, ColonyMeta> colonies = collectColonies();
        return ClaimSnapshot.from(allClaims, colonies);
    }

    private void scanRegionFiles(Path regionDir, Map<Long, int[]> dimensionClaims,
                                 Map<Path, CachedRegion> nextCache) {
        if (!Files.isDirectory(regionDir)) {
            return;
        }
        List<Path> regionFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.list(regionDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> REGION_FILE.matcher(path.getFileName().toString()).matches())
                    .forEach(regionFiles::add);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Unable to list region directory {}", regionDir, e);
            return;
        }
        regionFiles.sort(Path::compareTo);

        for (Path file : regionFiles) {
            Matcher matcher = REGION_FILE.matcher(file.getFileName().toString());
            if (!matcher.matches()) {
                continue;
            }
            int regionX;
            int regionZ;
            try {
                regionX = Integer.parseInt(matcher.group(1));
                regionZ = Integer.parseInt(matcher.group(2));
            } catch (NumberFormatException e) {
                continue;
            }
            long modified;
            long size;
            try {
                modified = Files.getLastModifiedTime(file).toMillis();
                size = Files.size(file);
            } catch (IOException e) {
                LOGGER.warn("Unable to stat region file {}", file, e);
                continue;
            }
            CachedRegion cached = cache.get(file);
            if (cached != null && cached.modified == modified && cached.size == size) {
                nextCache.put(file, cached);
                dimensionClaims.putAll(cached.claims);
                continue;
            }
            Map<Long, int[]> parsed = parseRegion(file, regionDir, regionX, regionZ);
            nextCache.put(file, new CachedRegion(modified, size, parsed));
            dimensionClaims.putAll(parsed);
        }
    }

    private Map<Long, int[]> parseRegion(Path file, Path regionDir, int regionX, int regionZ) {
        Map<Long, int[]> parsed = new HashMap<>();
        try (RegionFile regionFile = new RegionFile(file, regionDir, false)) {
            for (int localX = 0; localX < 32; localX++) {
                for (int localZ = 0; localZ < 32; localZ++) {
                    int chunkX = (regionX << 5) + localX;
                    int chunkZ = (regionZ << 5) + localZ;
                    ChunkPos pos = new ChunkPos(chunkX, chunkZ);
                    try (DataInputStream in = regionFile.getChunkDataInputStream(pos)) {
                        if (in == null) {
                            continue;
                        }
                        CompoundTag root = NbtIo.read(in);
                        if (root == null) {
                            continue;
                        }
                        int[] ids = extractClaimIds(root);
                        if (ids != null) {
                            parsed.put(pos.toLong(), ids);
                        }
                    } catch (IOException | RuntimeException e) {
                        LOGGER.debug("Skipping unreadable chunk {} in {}", pos, file, e);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Unable to read region file {}", file, e);
        }
        return parsed;
    }

    private static int[] extractClaimIds(CompoundTag root) {
        CompoundTag caps = root.getCompound(FORGE_CAPS_KEY);
        if (caps.size() == 0) {
            return null;
        }
        CompoundTag claim = caps.getCompound(CLOSE_COLONY_CAP_KEY);
        if (claim.size() == 0) {
            return null;
        }
        TreeSet<Integer> ids = new TreeSet<>();
        int owner = claim.getInt("id");
        if (owner > 0) {
            ids.add(owner);
        }
        collectIds(claim.getList("colonies", 10), ids);
        collectIds(claim.getList("buildingsClaim", 10), ids);
        return toArray(ids);
    }

    private static void collectIds(ListTag list, Set<Integer> ids) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int id = entry.getInt("id");
            if (id > 0) {
                ids.add(id);
            }
        }
    }

    private static void applyPendingStorage(ServerLevel level, Map<Long, int[]> dimensionClaims) {
        IChunkmanagerCapability capability = level
                .getCapability(MineColonies.CHUNK_STORAGE_UPDATE_CAP, null)
                .resolve()
                .orElse(null);
        if (capability == null) {
            return;
        }
        for (Map.Entry<ChunkPos, ChunkLoadStorage> entry : capability.getAllChunkStorages().entrySet()) {
            try {
                ChunkLoadStorage storage = entry.getValue();
                if (storage == null) {
                    continue;
                }
                CompoundTag tag = storage.toNBT();
                // When a storage contains building changes, applyToCap only handles building claims
                // and ignores the colony lists. Building claims are not separate chunks in our view.
                if (tag.getList("buildings", 10).size() > 0) {
                    continue;
                }
                long key = entry.getKey().toLong();
                TreeSet<Integer> ids = new TreeSet<>();
                int[] existing = dimensionClaims.get(key);
                if (existing != null) {
                    for (int id : existing) {
                        ids.add(id);
                    }
                }
                boolean changed = false;
                changed |= addFromStorageList(tag, "claimsToAdd", ids);
                changed |= addFromStorageList(tag, "coloniesToAdd", ids);
                ListTag removeList = tag.getList("coloniesToRemove", 10);
                for (int i = 0; i < removeList.size(); i++) {
                    int id = removeList.getCompound(i).getInt("colony");
                    if (id > 0 && ids.remove(id)) {
                        changed = true;
                    }
                }
                if (!changed) {
                    continue;
                }
                int[] result = toArray(ids);
                if (result == null) {
                    dimensionClaims.remove(key);
                } else {
                    dimensionClaims.put(key, result);
                }
            } catch (RuntimeException e) {
                LOGGER.debug("Skipping unreadable pending chunk storage", e);
            }
        }
    }

    private static boolean addFromStorageList(CompoundTag tag, String key, Set<Integer> ids) {
        boolean changed = false;
        ListTag list = tag.getList(key, 10);
        for (int i = 0; i < list.size(); i++) {
            int id = list.getCompound(i).getInt("colony");
            if (id > 0 && ids.add(id)) {
                changed = true;
            }
        }
        return changed;
    }

    private static void applyLoadedChunks(MinecraftServer server, ServerLevel level,
                                          Map<Long, int[]> dimClaims) {
        List<ServerPlayer> playersInLevel = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() == level) {
                playersInLevel.add(player);
            }
        }
        if (playersInLevel.isEmpty()) {
            return;
        }
        int radius = Math.min(Math.max(server.getPlayerList().getViewDistance() + 2, 2), 48);
        Set<Long> visited = new HashSet<>();
        for (ServerPlayer player : playersInLevel) {
            ChunkPos center = player.chunkPosition();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int chunkX = center.x + dx;
                    int chunkZ = center.z + dz;
                    long key = ChunkPos.asLong(chunkX, chunkZ);
                    if (!visited.add(key)) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                    if (chunk == null) {
                        // Unloaded chunks are not authoritative; keep the saved/pending result.
                        continue;
                    }
                    int[] ids = readLoadedClaimIds(chunk);
                    if (ids == null) {
                        dimClaims.remove(key);
                    } else {
                        dimClaims.put(key, ids);
                    }
                }
            }
        }
    }

    private static int[] readLoadedClaimIds(LevelChunk chunk) {
        IColonyTagCapability capability = chunk
                .getCapability(IColony.CLOSE_COLONY_CAP, null)
                .resolve()
                .orElse(null);
        if (capability == null) {
            return null;
        }
        TreeSet<Integer> ids = new TreeSet<>();
        List<Integer> staticClaims = capability.getStaticClaimColonies();
        if (staticClaims != null) {
            for (Integer id : staticClaims) {
                if (id != null && id > 0) {
                    ids.add(id);
                }
            }
        }
        int owner = capability.getOwningColony();
        if (owner > 0) {
            ids.add(owner);
        }
        Map<Integer, Set<BlockPos>> buildingClaims = capability.getAllClaimingBuildings();
        if (buildingClaims != null) {
            for (Integer id : buildingClaims.keySet()) {
                if (id != null && id > 0) {
                    ids.add(id);
                }
            }
        }
        return toArray(ids);
    }

    private static Map<Integer, ColonyMeta> collectColonies() {
        Map<Integer, ColonyMeta> colonies = new TreeMap<>();
        try {
            List<IColony> allColonies = IColonyManager.getInstance().getAllColonies();
            if (allColonies == null) {
                return colonies;
            }
            for (IColony colony : allColonies) {
                if (colony == null) {
                    continue;
                }
                try {
                    int id = colony.getID();
                    if (id <= 0) {
                        continue;
                    }
                    String name = colony.getName();
                    if (name == null || name.isBlank()) {
                        name = "Colony #" + id;
                    }
                    ChatFormatting formatting = colony.getTeamColonyColor();
                    Integer rgb = formatting == null ? null : formatting.getColor();
                    int color = rgb != null ? rgb & 0xFFFFFF : ClaimSnapshot.fallbackColor(id);
                    colonies.put(id, new ColonyMeta(id, name, color));
                } catch (RuntimeException e) {
                    LOGGER.debug("Skipping unreadable colony metadata", e);
                }
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Unable to read colony metadata", e);
        }
        return colonies;
    }

    private static int[] toArray(TreeSet<Integer> ids) {
        if (ids.isEmpty()) {
            return null;
        }
        int[] result = new int[ids.size()];
        int index = 0;
        for (int id : ids) {
            result[index++] = id;
        }
        return result;
    }

    private record CachedRegion(long modified, long size, Map<Long, int[]> claims) {
    }
}

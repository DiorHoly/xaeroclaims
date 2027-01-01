package io.github.diorholy.xaeroclaims.common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Immutable client/server view of claimed chunks. All collections use chunk positions packed with
 * {@link ChunkPos#asLong(int, int)}.
 */
public final class ClaimSnapshot {
    public static final ClaimSnapshot EMPTY = new ClaimSnapshot(Map.of(), Map.of());

    private static final int CODEC_VERSION = 1;
    private static final int MAX_COLONIES = 100_000;
    private static final int MAX_DIMENSIONS = 256;
    private static final int MAX_CHUNKS_PER_DIMENSION = 2_000_000;
    private static final int MAX_COLONY_IDS_PER_CHUNK = 64;
    private static final int MAX_NAME_LENGTH = 4096;

    private static final int[] FALLBACK_PALETTE = {
            0xF2B134, 0x2CC7D6, 0x63C76A, 0xEF5350,
            0xEC407A, 0xFFEE58, 0x42A5F5, 0x2E7D32,
            0x00838F, 0xC62828, 0x7E57C2, 0xD81B60,
            0x5C6BC0, 0x8D6E63, 0x9CCC65, 0x78909C
    };

    private final Map<ResourceKey<Level>, Map<Long, int[]>> claims;
    private final Map<ResourceKey<Level>, Set<Long>> highlightedRegions;
    private final Map<Integer, ColonyMeta> colonies;

    private ClaimSnapshot(Map<ResourceKey<Level>, Map<Long, int[]>> claims, Map<Integer, ColonyMeta> colonies) {
        this.claims = claims;
        this.colonies = colonies;

        Map<ResourceKey<Level>, Set<Long>> regions = new HashMap<>();
        for (Map.Entry<ResourceKey<Level>, Map<Long, int[]>> dimensionEntry : claims.entrySet()) {
            if (dimensionEntry.getValue().isEmpty()) {
                continue;
            }
            Set<Long> dimensionRegions = new HashSet<>();
            for (long chunkKey : dimensionEntry.getValue().keySet()) {
                int regionX = ChunkPos.getX(chunkKey) >> 5;
                int regionZ = ChunkPos.getZ(chunkKey) >> 5;
                dimensionRegions.add(ChunkPos.asLong(regionX, regionZ));
            }
            regions.put(dimensionEntry.getKey(), Collections.unmodifiableSet(dimensionRegions));
        }
        this.highlightedRegions = Collections.unmodifiableMap(regions);
    }

    public static ClaimSnapshot from(Map<ResourceKey<Level>, Map<Long, int[]>> rawClaims,
                                     Map<Integer, ColonyMeta> rawColonies) {
        Map<Integer, ColonyMeta> colonies = new TreeMap<>(rawColonies);
        Map<ResourceKey<Level>, Map<Long, int[]>> claims = new HashMap<>();
        for (Map.Entry<ResourceKey<Level>, Map<Long, int[]>> entry : rawClaims.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Map<Long, int[]> dimensionClaims = new TreeMap<>();
            for (Map.Entry<Long, int[]> chunkEntry : entry.getValue().entrySet()) {
                int[] ids = chunkEntry.getValue();
                if (ids != null && ids.length > 0) {
                    dimensionClaims.put(chunkEntry.getKey(), ids.clone());
                }
            }
            if (!dimensionClaims.isEmpty()) {
                claims.put(entry.getKey(), Collections.unmodifiableMap(dimensionClaims));
            }
        }
        if (claims.isEmpty() && colonies.isEmpty()) {
            return EMPTY;
        }
        return new ClaimSnapshot(Collections.unmodifiableMap(claims), Collections.unmodifiableMap(colonies));
    }

    public int[] claimAt(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        Map<Long, int[]> dimensionClaims = claims.get(dimension);
        if (dimensionClaims == null) {
            return null;
        }
        return dimensionClaims.get(ChunkPos.asLong(chunkX, chunkZ));
    }

    public boolean hasRegion(ResourceKey<Level> dimension, int regionX, int regionZ) {
        Set<Long> regions = highlightedRegions.get(dimension);
        return regions != null && regions.contains(ChunkPos.asLong(regionX, regionZ));
    }

    public Collection<ColonyMeta> colonies() {
        return colonies.values();
    }

    public ColonyMeta colony(int id) {
        return colonies.get(id);
    }

    public String colonyName(int id) {
        ColonyMeta meta = colonies.get(id);
        return meta != null ? meta.name() : "Colony #" + id;
    }

    public int colorFor(int id) {
        ColonyMeta meta = colonies.get(id);
        return meta != null ? meta.color() : fallbackColor(id);
    }

    public static int fallbackColor(int id) {
        return FALLBACK_PALETTE[Math.floorMod(id, FALLBACK_PALETTE.length)];
    }

    public byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(4096);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(CODEC_VERSION);

            out.writeInt(colonies.size());
            for (ColonyMeta meta : colonies.values()) {
                out.writeInt(meta.id());
                out.writeUTF(meta.name());
                out.writeInt(meta.color());
            }

            out.writeInt(claims.size());
            for (Map.Entry<ResourceKey<Level>, Map<Long, int[]>> dimensionEntry : claims.entrySet()) {
                out.writeUTF(dimensionEntry.getKey().location().toString());
                Map<Long, int[]> dimensionClaims = dimensionEntry.getValue();
                out.writeInt(dimensionClaims.size());
                for (Map.Entry<Long, int[]> chunkEntry : dimensionClaims.entrySet()) {
                    out.writeLong(chunkEntry.getKey());
                    int[] ids = chunkEntry.getValue();
                    out.writeInt(ids.length);
                    for (int id : ids) {
                        out.writeInt(id);
                    }
                }
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to encode claim snapshot", e);
        }
    }

    public static ClaimSnapshot decode(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int version = in.readByte() & 0xFF;
            if (version != CODEC_VERSION) {
                throw new IllegalArgumentException("Unsupported claim snapshot version " + version);
            }
            return readBody(in);
        } catch (IOException e) {
            throw new IllegalArgumentException("Malformed claim snapshot", e);
        }
    }

    /**
     * Reads a snapshot body without closing the stream, so several snapshots can share one packet stream.
     */
    public static ClaimSnapshot readBody(DataInputStream in) throws IOException {
        int colonyCount = readBoundedCount(in, MAX_COLONIES, "colonies");
        Map<Integer, ColonyMeta> colonies = new HashMap<>();
        for (int i = 0; i < colonyCount; i++) {
            int id = in.readInt();
            if (id <= 0) {
                throw new IllegalArgumentException("Invalid colony id " + id);
            }
            String name = in.readUTF();
            if (name.length() > MAX_NAME_LENGTH) {
                throw new IllegalArgumentException("Colony name too long");
            }
            int color = in.readInt() & 0xFFFFFF;
            if (colonies.put(id, new ColonyMeta(id, name, color)) != null) {
                throw new IllegalArgumentException("Duplicate colony id " + id);
            }
        }

        int dimensionCount = readBoundedCount(in, MAX_DIMENSIONS, "dimensions");
        Map<ResourceKey<Level>, Map<Long, int[]>> claims = new HashMap<>();
        for (int d = 0; d < dimensionCount; d++) {
            String dimensionName = in.readUTF();
            ResourceLocation location;
            try {
                location = new ResourceLocation(dimensionName);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid dimension id " + dimensionName, e);
            }
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, location);
            int chunkCount = readBoundedCount(in, MAX_CHUNKS_PER_DIMENSION, "chunks");
            Map<Long, int[]> dimensionClaims = new HashMap<>();
            for (int c = 0; c < chunkCount; c++) {
                long key = in.readLong();
                int idCount = readBoundedCount(in, MAX_COLONY_IDS_PER_CHUNK, "colony ids");
                int[] ids = new int[idCount];
                for (int i = 0; i < idCount; i++) {
                    int id = in.readInt();
                    if (id <= 0) {
                        throw new IllegalArgumentException("Invalid claim colony id " + id);
                    }
                    ids[i] = id;
                }
                if (dimensionClaims.put(key, ids) != null) {
                    throw new IllegalArgumentException("Duplicate chunk in snapshot");
                }
            }
            if (claims.put(dimension, dimensionClaims) != null) {
                throw new IllegalArgumentException("Duplicate dimension in snapshot");
            }
        }
        return from(claims, colonies);
    }

    private static int readBoundedCount(DataInputStream in, int maximum, String what) throws IOException {
        int count = in.readInt();
        if (count < 0 || count > maximum) {
            throw new IllegalArgumentException("Invalid " + what + " count " + count);
        }
        return count;
    }

    public List<Integer> colonyIds() {
        return new ArrayList<>(colonies.keySet());
    }
}

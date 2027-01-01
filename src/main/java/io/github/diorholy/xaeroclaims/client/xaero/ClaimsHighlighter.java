package io.github.diorholy.xaeroclaims.client.xaero;

import io.github.diorholy.xaeroclaims.client.ClientClaimData;
import io.github.diorholy.xaeroclaims.common.ClaimSnapshot;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.highlight.ChunkHighlighter;

/**
 * Xaero World Map highlighter for MineColonies claims. Chunk colours use Xaero's packed
 * colour layout: blue in bits 24..31, green in bits 16..23, red in bits 8..15 and alpha in
 * the lowest byte (bits 0..7).
 */
public final class ClaimsHighlighter extends ChunkHighlighter {
    private static final int FILL_ALPHA = 90;
    private static final int BORDER_ALPHA = 217;

    public ClaimsHighlighter() {
        super(true);
    }

    @Override
    public boolean regionHasHighlights(ResourceKey<Level> dimension, int regionX, int regionZ) {
        return ClientClaimData.getSnapshot().hasRegion(dimension, regionX, regionZ);
    }

    @Override
    protected int[] getColors(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        ClaimSnapshot snapshot = ClientClaimData.getSnapshot();
        int[] ids = snapshot.claimAt(dimension, chunkX, chunkZ);
        if (ids == null) {
            return null;
        }
        int formatted = toXaeroColor(snapshot.colorFor(ids[0]));
        int centerColor = formatted | FILL_ALPHA;
        int sideColor = formatted | BORDER_ALPHA;
        resultStore[0] = centerColor;
        resultStore[1] = sameClaim(snapshot, dimension, chunkX, chunkZ - 1, ids) ? centerColor : sideColor;
        resultStore[2] = sameClaim(snapshot, dimension, chunkX + 1, chunkZ, ids) ? centerColor : sideColor;
        resultStore[3] = sameClaim(snapshot, dimension, chunkX, chunkZ + 1, ids) ? centerColor : sideColor;
        resultStore[4] = sameClaim(snapshot, dimension, chunkX - 1, chunkZ, ids) ? centerColor : sideColor;
        return resultStore;
    }

    private static boolean sameClaim(ClaimSnapshot snapshot, ResourceKey<Level> dimension,
                                     int chunkX, int chunkZ, int[] currentIds) {
        int[] neighborIds = snapshot.claimAt(dimension, chunkX, chunkZ);
        return neighborIds != null && Arrays.equals(neighborIds, currentIds);
    }

    private static int toXaeroColor(int rgb) {
        return (((rgb >> 0) & 0xFF) << 8)
                | (((rgb >> 8) & 0xFF) << 16)
                | (((rgb >> 16) & 0xFF) << 24);
    }

    @Override
    public int calculateRegionHash(ResourceKey<Level> dimension, int regionX, int regionZ) {
        ClaimSnapshot snapshot = ClientClaimData.getSnapshot();
        if (!snapshot.hasRegion(dimension, regionX, regionZ)) {
            return 0;
        }
        long hash = 1125899906842597L;
        int baseChunkX = regionX << 5;
        int baseChunkZ = regionZ << 5;
        // Include a one-chunk border because border colours depend on neighbouring regions too.
        for (int dz = -1; dz <= 32; dz++) {
            for (int dx = -1; dx <= 32; dx++) {
                int chunkX = baseChunkX + dx;
                int chunkZ = baseChunkZ + dz;
                int[] ids = snapshot.claimAt(dimension, chunkX, chunkZ);
                hash = hash * 31L + chunkX;
                hash = hash * 31L + chunkZ;
                if (ids == null) {
                    hash = hash * 31L;
                    continue;
                }
                hash = hash * 31L + ids.length;
                for (int id : ids) {
                    hash = hash * 31L + id;
                    hash = hash * 31L + snapshot.colorFor(id);
                    hash = hash * 31L + snapshot.colonyName(id).hashCode();
                }
            }
        }
        return (int) (hash ^ (hash >>> 32));
    }

    @Override
    public boolean chunkIsHighlit(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return ClientClaimData.getSnapshot().claimAt(dimension, chunkX, chunkZ) != null;
    }

    @Override
    public Component getChunkHighlightSubtleTooltip(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        ClaimSnapshot snapshot = ClientClaimData.getSnapshot();
        int[] ids = snapshot.claimAt(dimension, chunkX, chunkZ);
        if (ids == null) {
            return null;
        }
        MutableComponent names = Component.empty();
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) {
                names.append(Component.literal(" / ").withStyle(ChatFormatting.GRAY));
            }
            names.append(Component.literal(snapshot.colonyName(ids[i])).withStyle(ChatFormatting.WHITE));
        }
        return Component.literal("\u25A0 ").withStyle(style -> style.withColor(snapshot.colorFor(ids[0])))
                .append(Component.translatable("xaeroclaims.tooltip.claim", names));
    }

    @Override
    public Component getChunkHighlightBluntTooltip(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return null;
    }

    @Override
    public void addMinimapBlockHighlightTooltips(List<Component> tooltip, ResourceKey<Level> dimension,
                                                 int blockX, int blockZ, int width) {
        // Only the fullscreen world map is supported.
    }
}

package io.github.diorholy.xaeroclaims.client;

import io.github.diorholy.xaeroclaims.common.ClaimSnapshot;
import io.github.diorholy.xaeroclaims.network.SyncClaimsMessage;
import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClientClaimData {
    private static final Logger LOGGER = LoggerFactory.getLogger("xaeroclaims");
    private static final int MAX_SNAPSHOT_BYTES = 8 * 1024 * 1024;
    private static final Map<Integer, PendingTransfer> PENDING = new LinkedHashMap<>();
    private static ClaimSnapshot serverSnapshot = ClaimSnapshot.EMPTY;
    private static boolean serverSnapshotActive;
    private static ClaimSnapshot localSnapshot = ClaimSnapshot.EMPTY;
    private static volatile ClaimSnapshot snapshot = ClaimSnapshot.EMPTY;

    private ClientClaimData() {
    }

    public static ClaimSnapshot getSnapshot() {
        return snapshot;
    }

    public static void receive(SyncClaimsMessage message) {
        if (message.partCount() == 1) {
            applyPayload(message.data());
            return;
        }
        if (message.data().length > MAX_SNAPSHOT_BYTES) {
            return;
        }
        PendingTransfer transfer = PENDING.get(message.transferId());
        if (transfer == null) {
            // Parts for one transfer arrive consecutively; anything older is abandoned.
            PENDING.clear();
            transfer = new PendingTransfer(message.partCount());
            PENDING.put(message.transferId(), transfer);
        }
        if (transfer.partCount != message.partCount()) {
            PENDING.clear();
            return;
        }
        if (transfer.parts[message.partIndex()] == null) {
            if (transfer.totalBytes + message.data().length > MAX_SNAPSHOT_BYTES) {
                PENDING.clear();
                return;
            }
            transfer.parts[message.partIndex()] = message.data();
            transfer.totalBytes += message.data().length;
            transfer.receivedParts++;
        }
        if (transfer.receivedParts != transfer.partCount) {
            return;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(transfer.totalBytes);
        for (byte[] part : transfer.parts) {
            out.write(part, 0, part.length);
        }
        PENDING.clear();
        applyPayload(out.toByteArray());
    }

    private static void applyPayload(byte[] payload) {
        try {
            ClaimSnapshot decoded = ClaimSnapshot.decode(payload);
            serverSnapshot = decoded;
            serverSnapshotActive = true;
            snapshot = decoded;
            LOGGER.info("Applied server claim snapshot with {} colonies", decoded.colonies().size());
            ClientHooks.refreshMapCaches();
        } catch (RuntimeException e) {
            LOGGER.warn("Ignoring malformed claim snapshot from server", e);
        }
    }

    /**
     * Called from the client-side MineColonies chunk capability collector. Used when the server
     * does not run this mod (or before its first snapshot arrives).
     */
    public static void updateLocalSnapshot(ClaimSnapshot next) {
        localSnapshot = next;
        if (!serverSnapshotActive) {
            snapshot = next;
            ClientHooks.refreshMapCaches();
        }
    }

    public static void reset() {
        PENDING.clear();
        serverSnapshot = ClaimSnapshot.EMPTY;
        serverSnapshotActive = false;
        localSnapshot = ClaimSnapshot.EMPTY;
        snapshot = ClaimSnapshot.EMPTY;
        ClientHooks.refreshMapCaches();
    }

    private static final class PendingTransfer {
        final int partCount;
        final byte[][] parts;
        int receivedParts;
        int totalBytes;

        PendingTransfer(int partCount) {
            this.partCount = partCount;
            this.parts = new byte[partCount][];
        }
    }
}

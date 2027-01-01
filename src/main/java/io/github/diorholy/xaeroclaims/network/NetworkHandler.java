package io.github.diorholy.xaeroclaims.network;

import io.github.diorholy.xaeroclaims.XaeroClaimsMod;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    public static final int MAX_PART_BYTES = 24_000;
    public static final int MAX_PARTS = 4096;
    private static final String PROTOCOL_VERSION = "1";
    private static final AtomicInteger NEXT_TRANSFER_ID = new AtomicInteger();

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(XaeroClaimsMod.MOD_ID, "claims"),
            () -> PROTOCOL_VERSION,
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION),
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION));

    private NetworkHandler() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, SyncClaimsMessage.class,
                SyncClaimsMessage::encode, SyncClaimsMessage::decode, SyncClaimsMessage::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendSnapshot(ServerPlayer player, byte[] payload) {
        if (payload.length > MAX_PART_BYTES * MAX_PARTS) {
            throw new IllegalArgumentException("Claim snapshot is too large to send");
        }
        if (!CHANNEL.isRemotePresent(player.connection.connection)) {
            return;
        }
        int transferId = NEXT_TRANSFER_ID.getAndIncrement();
        int partCount = Math.max(1, (payload.length + MAX_PART_BYTES - 1) / MAX_PART_BYTES);
        for (int partIndex = 0; partIndex < partCount; partIndex++) {
            int from = partIndex * MAX_PART_BYTES;
            int to = Math.min(payload.length, from + MAX_PART_BYTES);
            byte[] part = java.util.Arrays.copyOfRange(payload, from, to);
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncClaimsMessage(transferId, partIndex, partCount, part));
        }
    }
}

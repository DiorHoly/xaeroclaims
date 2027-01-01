package io.github.diorholy.xaeroclaims.network;

import io.github.diorholy.xaeroclaims.client.ClientClaimData;
import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record SyncClaimsMessage(int transferId, int partIndex, int partCount, byte[] data) {
    public SyncClaimsMessage {
        if (partCount <= 0 || partCount > NetworkHandler.MAX_PARTS) {
            throw new IllegalArgumentException("Invalid part count " + partCount);
        }
        if (partIndex < 0 || partIndex >= partCount) {
            throw new IllegalArgumentException("Invalid part index " + partIndex);
        }
        if (data == null || data.length > NetworkHandler.MAX_PART_BYTES) {
            throw new IllegalArgumentException("Invalid part size");
        }
    }

    public static void encode(SyncClaimsMessage message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.transferId);
        buf.writeVarInt(message.partIndex);
        buf.writeVarInt(message.partCount);
        buf.writeByteArray(message.data);
    }

    public static SyncClaimsMessage decode(FriendlyByteBuf buf) {
        int transferId = buf.readVarInt();
        int partIndex = buf.readVarInt();
        int partCount = buf.readVarInt();
        if (partCount <= 0 || partCount > NetworkHandler.MAX_PARTS || partIndex < 0 || partIndex >= partCount) {
            throw new DecoderException("Invalid claim snapshot part header");
        }
        byte[] data = buf.readByteArray(NetworkHandler.MAX_PART_BYTES);
        return new SyncClaimsMessage(transferId, partIndex, partCount, data);
    }

    public static void handle(SyncClaimsMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientClaimData.receive(message)));
        context.setPacketHandled(true);
    }
}

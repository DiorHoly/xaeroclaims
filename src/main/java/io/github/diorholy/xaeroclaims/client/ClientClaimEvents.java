package io.github.diorholy.xaeroclaims.client;

import com.minecolonies.core.event.ClientChunkUpdatedEvent;
import io.github.diorholy.xaeroclaims.XaeroClaimsMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = XaeroClaimsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientClaimEvents {
    private ClientClaimEvents() {
    }

    @SubscribeEvent
    public static void onClientChunkUpdated(ClientChunkUpdatedEvent event) {
        ClientClaimCollector.onChunkUpdated(event.getChunk());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ClientClaimCollector.tick(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientClaimData.reset();
        ClientClaimCollector.reset();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientClaimData.reset();
        ClientClaimCollector.reset();
    }
}

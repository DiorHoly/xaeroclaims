package io.github.diorholy.xaeroclaims;

import io.github.diorholy.xaeroclaims.network.NetworkHandler;
import net.minecraftforge.fml.common.Mod;

@Mod(XaeroClaimsMod.MOD_ID)
public final class XaeroClaimsMod {
    public static final String MOD_ID = "xaeroclaims";

    public XaeroClaimsMod() {
        NetworkHandler.register();
    }
}

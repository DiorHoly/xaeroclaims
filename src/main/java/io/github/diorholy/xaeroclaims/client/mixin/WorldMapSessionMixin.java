package io.github.diorholy.xaeroclaims.client.mixin;

import io.github.diorholy.xaeroclaims.client.xaero.ClaimsHighlighter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xaero.map.highlight.HighlighterRegistry;

@Mixin(targets = "xaero.map.WorldMapSession", remap = false)
public abstract class WorldMapSessionMixin {
    @Redirect(
            method = "init",
            at = @At(value = "INVOKE", target = "Lxaero/map/highlight/HighlighterRegistry;end()V"),
            remap = false
    )
    private void xaeroclaims$registerClaimsHighlighter(HighlighterRegistry registry) {
        registry.register(new ClaimsHighlighter());
        registry.end();
    }
}

package io.github.diorholy.xaeroclaims.common;

/**
 * Small, immutable description of a colony shown in tooltips and used for map colours.
 */
public record ColonyMeta(int id, String name, int color) {
    public ColonyMeta {
        if (name == null || name.isBlank()) {
            name = "Colony #" + id;
        }
        name = name.replace('\u00a7', ' ');
        if (name.length() > 64) {
            name = name.substring(0, 64);
        }
        color &= 0xFFFFFF;
    }
}

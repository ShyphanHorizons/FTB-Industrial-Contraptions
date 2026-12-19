package com.ftbicolor.client;

/**
 * Machine appearance is supplied by the official FTB Industrial Colorations
 * per-colour model and texture overrides in the built-in resource pack.
 *
 * Do not register a DyeColor BlockColor here: the original implementation does
 * not multiply every model face by DyeColor.getTextureDiffuseColor(). That
 * blanket tint darkens black twice and colours accents/screens that the original
 * texture set intentionally leaves untouched.
 */
public final class FTBIColorClientEvents {
    private FTBIColorClientEvents() {
    }
}

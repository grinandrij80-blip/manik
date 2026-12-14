package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;

/** Client side of /night: turns the level sent by the server into the value the lightmap shader reads. */
public final class NightClient {
    private static int level;

    public static void setLevel(int value) {
        level = value;
    }

    /**
     * Replaces the brightness (gamma) value of the lightmap. A negative result tells
     * assets/minecraft/shaders/core/lightmap.fsh how strong the darkness is (-1 = level 5).
     * The brightness slider fades out during dusk first, then the darkness fades in, so there is no jump.
     */
    public static float brightness(float gamma) {
        Minecraft minecraft = Minecraft.getInstance();
        if (level <= 0 || minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD) return gamma;
        float sky = minecraft.gameRenderer.getMainCamera().attributeProbe()
                .getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1.0F);
        float night = Math.max(0.0F, Math.min(1.0F, (1.0F - sky) / 0.7F));
        if (night <= 0.5F) return gamma * (1.0F - 2.0F * night);
        return -(level / (float) NightSettings.MAX_LEVEL) * (2.0F * night - 1.0F);
    }

    private NightClient() {}
}

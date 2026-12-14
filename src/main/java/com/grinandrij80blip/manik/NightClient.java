package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;

/** Client side of /night: turns the level sent by the server into the value the lightmap shader reads. */
public final class NightClient {
    private static int level;

    public static void setLevel(int value) {
        level = value;
    }

    /** How strong the darkness is right now: 0 by day or on level 0, 1 on a level 5 night. */
    private static float strength() {
        Minecraft minecraft = Minecraft.getInstance();
        if (level <= 0 || minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD) return 0.0F;
        float sky = minecraft.gameRenderer.getMainCamera().attributeProbe()
                .getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1.0F);
        float night = Math.max(0.0F, Math.min(1.0F, (0.7F - sky) / 0.4F)); // fades in through dusk
        return night * level / NightSettings.MAX_LEVEL;
    }

    /**
     * Replaces the brightness (gamma) value of the lightmap. The player's gamma (0..1) stays in it and the
     * darkness strength is added as whole steps of 2, so assets/minecraft/shaders/core/lightmap.fsh gets both.
     */
    public static float brightness(float gamma) {
        return gamma + 2.0F * Math.round(strength() * 1000.0F);
    }

    /** Darkens the sky, horizon fog, clouds and a little the stars as the camera reads them. */
    public static Object sky(EnvironmentAttribute<?> attribute, Object value) {
        boolean color = attribute == EnvironmentAttributes.SKY_COLOR || attribute == EnvironmentAttributes.FOG_COLOR
                || attribute == EnvironmentAttributes.CLOUD_COLOR;
        boolean stars = attribute == EnvironmentAttributes.STAR_BRIGHTNESS;
        if (!color && !stars) return value;
        float strength = strength();
        if (strength <= 0.0F) return value;
        if (stars) return (Float) value * (1.0F - 0.5F * strength);
        float dim = (float) Math.pow(1.0F - strength, 1.5) * 0.96F + 0.04F;
        int argb = (Integer) value;
        int red = (int) (((argb >> 16) & 255) * dim);
        int green = (int) (((argb >> 8) & 255) * dim);
        int blue = (int) ((argb & 255) * dim);
        return (argb & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }

    private NightClient() {}
}

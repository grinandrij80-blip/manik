package com.grinandrij80blip.manik;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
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

    private static final int STEPS = 50;
    private static final RenderPipeline[] PIPELINES = new RenderPipeline[STEPS + 1];

    /**
     * The pipeline that draws the lightmap. At night on level 1-5 it is our own one with our own shader file,
     * otherwise the game's. The values the game passes to its shader are never changed, so if anything here
     * does not work the night just stays vanilla.
     */
    public static RenderPipeline lightmap(RenderPipeline vanilla) {
        int step = Math.round(strength() * STEPS);
        if (step <= 0) return vanilla;
        if (PIPELINES[step] == null) {
            PIPELINES[step] = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath(ManikMod.MOD_ID, "pipeline/night_lightmap_" + step))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(Identifier.fromNamespaceAndPath(ManikMod.MOD_ID, "core/night_lightmap"))
                    .withShaderDefine("MANIK_NIGHT", step / (float) STEPS)
                    .withUniform("LightmapInfo", UniformType.UNIFORM_BUFFER)
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withDepthWrite(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();
        }
        return PIPELINES[step];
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

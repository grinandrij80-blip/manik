package com.grinandrij80blip.manik.mixin;

import com.grinandrij80blip.manik.NightClient;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    /** The seventh float written to the lightmap uniforms is BrightnessFactor. */
    @ModifyArg(method = "updateLightTexture", require = 0, at = @At(value = "INVOKE", ordinal = 6,
            target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;"))
    private float manik$nightDarkness(float gamma) {
        return NightClient.brightness(gamma);
    }
}

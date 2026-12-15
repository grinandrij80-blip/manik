package com.grinandrij80blip.manik.mixin;

import com.grinandrij80blip.manik.NightClient;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @ModifyArg(method = "updateLightTexture", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    private RenderPipeline manik$nightPipeline(RenderPipeline vanilla) {
        return NightClient.lightmap(vanilla);
    }
}

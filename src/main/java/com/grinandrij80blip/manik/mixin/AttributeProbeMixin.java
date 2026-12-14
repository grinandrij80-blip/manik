package com.grinandrij80blip.manik.mixin;

import com.grinandrij80blip.manik.NightClient;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
public abstract class AttributeProbeMixin {
    /** The camera reads sky, fog and cloud colors through this probe. */
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true, require = 0)
    private void manik$darkSky(EnvironmentAttribute<?> attribute, float partialTick,
                               CallbackInfoReturnable<Object> cir) {
        Object value = cir.getReturnValue();
        Object dimmed = NightClient.sky(attribute, value);
        if (dimmed != value) cir.setReturnValue(dimmed);
    }
}

package com.grinandrij80blip.manik;

import net.minecraft.resources.Identifier;

/** Animation inputs for the survivor model, plus the owner's skin. */
public final class SurvivorRenderState extends ManiacBodyRenderState {
    public Identifier skin;
    public boolean slim;
    public boolean sprinting;
    public boolean carrying;

    public boolean aimRight;
    public boolean aimLeft;
    public final net.minecraft.client.renderer.item.ItemStackRenderState headItem =
            new net.minecraft.client.renderer.item.ItemStackRenderState();
}

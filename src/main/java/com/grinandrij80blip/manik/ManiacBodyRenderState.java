package com.grinandrij80blip.manik;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Per-frame animation inputs for the maniac model. */
public class ManiacBodyRenderState extends LivingEntityRenderState {
    public float walkPos;
    public float walkSpeed;
    /** Progress of the current claw swing, 0 when idle. */
    public float attack;
    /** 0 standing .. 1 fully crouched. */
    public float crouch;
    /** True when the local player is this maniac and looks through their own eyes. */
    public boolean hiddenFromOwner;
    /** Beekeeper: wings are out. Angel: wings are spread for flight. */
    public boolean wings;
    /** Old low-res model set is selected (/models old). */
    public boolean legacy;
    /** Owner is in the air and its vertical speed (for jump poses). */
    public boolean airborne;
    public float vy;
    /** Items in the owner's hands (drawn on our own hands). */
    public final net.minecraft.client.renderer.item.ItemStackRenderState rightItem =
            new net.minecraft.client.renderer.item.ItemStackRenderState();
    public final net.minecraft.client.renderer.item.ItemStackRenderState leftItem =
            new net.minecraft.client.renderer.item.ItemStackRenderState();
}

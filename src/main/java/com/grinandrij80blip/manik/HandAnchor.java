package com.grinandrij80blip.manik;

import com.mojang.blaze3d.vertex.PoseStack;

/** A model that can tell where its hands are, so held items can be drawn on them. */
public interface HandAnchor {
    /**
     * Moves the pose stack to the hand of the given side, in the frame the vanilla item-in-hand layer expects
     * (it then walks 10/16 of a block "down the arm" from the origin).
     */
    void toHand(boolean left, PoseStack poseStack);

    /**
     * Call at the elbow. {@code scale} undoes the renderer's model scale (4 for hi-res models, else 1) and
     * {@code gripBlocks} is the distance from the elbow to the palm, in blocks.
     */
    static void finish(PoseStack poseStack, float scale, float gripBlocks) {
        if (scale != 1.0F) poseStack.scale(scale, scale, scale);
        poseStack.translate(0.0F, gripBlocks - 0.625F, 0.0F);
    }
}

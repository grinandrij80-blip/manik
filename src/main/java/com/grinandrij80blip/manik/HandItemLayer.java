package com.grinandrij80blip.manik;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws the owner's held items on the hands of our own models. */
public final class HandItemLayer<S extends ManiacBodyRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
    private final RenderLayerParent<S, M> parent;

    public HandItemLayer(RenderLayerParent<S, M> parent) {
        super(parent);
        this.parent = parent;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (!(this.parent.getModel() instanceof HandAnchor anchor)) return;
        draw(poseStack, collector, light, state, anchor, state.rightItem, false);
        draw(poseStack, collector, light, state, anchor, state.leftItem, true);
    }

    private static void draw(PoseStack poseStack, SubmitNodeCollector collector, int light,
                             ManiacBodyRenderState state, HandAnchor anchor, ItemStackRenderState item, boolean left) {
        if (item.isEmpty()) return;
        poseStack.pushPose();
        anchor.toHand(left, poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.translate((left ? -1.0F : 1.0F) / 16.0F, 0.125F, -0.625F);
        item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}

package com.grinandrij80blip.manik;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws the headlamp on the head of the survivor model. */
public final class HeadItemLayer extends RenderLayer<SurvivorRenderState, EntityModel<SurvivorRenderState>> {
    private final RenderLayerParent<SurvivorRenderState, EntityModel<SurvivorRenderState>> parent;

    public HeadItemLayer(RenderLayerParent<SurvivorRenderState, EntityModel<SurvivorRenderState>> parent) {
        super(parent);
        this.parent = parent;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SurvivorRenderState state,
                       float yRot, float xRot) {
        if (state.headItem.isEmpty() || !(this.parent.getModel() instanceof SurvivorBodyModel model)) return;
        poseStack.pushPose();
        model.toHead(poseStack);
        // the same placement vanilla uses for items worn as a hat
        poseStack.translate(0.0F, -0.25F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.625F, -0.625F, -0.625F);
        state.headItem.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}

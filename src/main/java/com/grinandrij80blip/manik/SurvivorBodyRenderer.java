package com.grinandrij80blip.manik;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Draws the survivor stand-in with the owner's own skin. */
public final class SurvivorBodyRenderer
        extends LivingEntityRenderer<ManiacBodyEntity, SurvivorRenderState, EntityModel<SurvivorRenderState>> {
    private static final Identifier FALLBACK =
            Identifier.parse("minecraft:textures/entity/player/wide/steve.png");
    private static final Identifier MINION_SKIN = Identifier.parse("manik:textures/entity/survivor_minion.png");
    private SurvivorBodyRenderer slimRenderer;
    private static final Identifier MINION_SKIN_HD = Identifier.parse("manik:textures/entity/survivor_minion_hd.png");
    private boolean minion;
    private boolean facePass;

    /** Resurrected survivor: fixed masked-corpse texture and a slightly smaller body. */
    public SurvivorBodyRenderer asMinion() {
        this.minion = true;
        return this;
    }

    public SurvivorBodyRenderer(EntityRendererProvider.Context context, EntityModel<SurvivorRenderState> model) {
        super(context, model, 0.5F);
        this.addLayer(new HandItemLayer<>(this));
        this.addLayer(new HeadItemLayer(this));
    }

    public SurvivorBodyRenderer withSlim(EntityRendererProvider.Context context, EntityModel<SurvivorRenderState> slim) {
        this.slimRenderer = new SurvivorBodyRenderer(context, slim);
        return this;
    }

    @Override
    public SurvivorRenderState createRenderState() {
        return new SurvivorRenderState();
    }

    @Override
    public Identifier getTextureLocation(SurvivorRenderState state) {
        if (facePass) return DanielClient.FACE_ID;
        return state.skin != null ? state.skin : FALLBACK;
    }

    @Override
    protected boolean shouldShowName(ManiacBodyEntity entity, double distanceToCameraSq) {
        return false;
    }

    @Override
    public void extractRenderState(ManiacBodyEntity entity, SurvivorRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.walkPos = Mth.lerp(partialTick, entity.animPosO, entity.animPos);
        state.walkSpeed = Mth.lerp(partialTick, entity.animSpeedO, entity.animSpeed);
        state.attack = entity.getAttackAnim(partialTick);
        state.hiddenFromOwner = false;
        state.crouch = Mth.lerp(partialTick, entity.crouchO, entity.crouch);
        HandItems.clear(state);
        state.legacy = entity.isLegacy();
        state.skin = null;
        state.slim = false;
        state.sprinting = false;
        state.carrying = false;
        state.aimRight = false;
        state.aimLeft = false;
        state.headItem.clear();

        Entity owner = entity.getOwner();
        if (owner instanceof LivingEntity player) {
            state.x = Mth.lerp(partialTick, owner.xOld, owner.getX());
            state.y = Mth.lerp(partialTick, owner.yOld, owner.getY());
            state.z = Mth.lerp(partialTick, owner.zOld, owner.getZ());
            float bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            float headRot = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
            state.bodyRot = bodyRot;
            state.yRot = Mth.wrapDegrees(headRot - bodyRot);
            state.xRot = Mth.lerp(partialTick, player.xRotO, player.getXRot());
            state.walkPos = player.walkAnimation.position(partialTick);
            state.walkSpeed = player.walkAnimation.speed(partialTick);
            state.attack = player.getAttackAnim(partialTick);
            state.airborne = !player.onGround() && !player.isInWater();
            state.vy = (float) player.getDeltaMovement().y;
            state.sprinting = player.isSprinting();
            HandItems.fill(state, player);
            boolean rightHanded = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
            boolean mainLit = isLit(player.getMainHandItem());
            boolean offLit = isLit(player.getOffhandItem());
            state.aimRight = rightHanded ? mainLit : offLit;
            state.aimLeft = rightHanded ? offLit : mainLit;
            var helmet = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
            if (helmet.is(ManikItems.HEADLAMP.get())) {
                Minecraft.getInstance().getItemModelResolver().updateForTopItem(state.headItem, helmet,
                        net.minecraft.world.item.ItemDisplayContext.HEAD, Minecraft.getInstance().level, null, 0);
            }
            state.carrying = CarryState.carrierId() == player.getId();

            if (player instanceof AbstractClientPlayer clientPlayer) {
                var skin = clientPlayer.getSkin();
                state.skin = skin.body().texturePath();
                state.slim = !minion && skin.model().toString().equalsIgnoreCase("slim");
                if (minion) state.skin = state.legacy ? MINION_SKIN : MINION_SKIN_HD; // new = detailed 256 px
            }
            Minecraft minecraft = Minecraft.getInstance();
            state.hiddenFromOwner = owner == minecraft.player
                    && minecraft.options.getCameraType().isFirstPerson();
        }
    }

    private static boolean isLit(net.minecraft.world.item.ItemStack stack) {
        return stack.is(ManikItems.FLASHLIGHT.get()) && FlashlightItem.isOn(stack);
    }

    @Override
    public void submit(SurvivorRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.hiddenFromOwner) return;
        if (minion) {
            poseStack.pushPose();
            poseStack.scale(0.9F, 0.9F, 0.9F);
            super.submit(state, poseStack, collector, cameraState);
            poseStack.popPose();
            return;
        }
        if (state.slim && slimRenderer != null) {
            slimRenderer.submit(state, poseStack, collector, cameraState);
            return;
        }
        super.submit(state, poseStack, collector, cameraState);
        if (DanielClient.faceReady()) {
            // second pass over the same body: only the face pixels are opaque
            facePass = true;
            try {
                super.submit(state, poseStack, collector, cameraState);
            } finally {
                facePass = false;
            }
        }
    }
}

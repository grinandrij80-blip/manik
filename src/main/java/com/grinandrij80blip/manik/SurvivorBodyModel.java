package com.grinandrij80blip.manik;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Player-shaped model that uses the owner's normal 64x64 skin, but every arm and leg is split in two
 * so that elbows and knees can bend. Layout and size are the same as the vanilla player.
 */
public final class SurvivorBodyModel extends EntityModel<SurvivorRenderState> implements HandAnchor {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.parse("manik:survivor_body"), "main");
    public static final ModelLayerLocation LAYER_SLIM =
            new ModelLayerLocation(Identifier.parse("manik:survivor_body_slim"), "main");

    private static final float HIP = 12.0F;

    private final ModelPart head;
    private final ModelPart torso;
    private final ModelPart armR, foreR, armL, foreL;
    private final ModelPart legR, shinR, legL, shinL;

    public SurvivorBodyModel(ModelPart root) {
        super(root);
        this.torso = root.getChild("torso");
        this.head = this.torso.getChild("head");
        this.armR = this.torso.getChild("arm_r");
        this.foreR = this.armR.getChild("fore_r");
        this.armL = this.torso.getChild("arm_l");
        this.foreL = this.armL.getChild("fore_l");
        this.legR = root.getChild("leg_r");
        this.shinR = this.legR.getChild("shin_r");
        this.legL = root.getChild("leg_l");
        this.shinL = this.legL.getChild("shin_l");
    }

    private static CubeListBuilder limb(int u, int v, float x, float y, float w, float h, float d, CubeDeformation def) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, -2.0F - (d - 4.0F) / 2.0F, w, h, d, def);
    }

    public static LayerDefinition createBodyLayer(boolean slim) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation none = CubeDeformation.NONE;
        CubeDeformation outer = new CubeDeformation(0.25F);
        float aw = slim ? 3.0F : 4.0F;
        float rx = slim ? -2.0F : -3.0F; // right arm box start
        float lx = -1.0F;                // left arm box start

        PartDefinition torso = root.addOrReplaceChild("torso",
                CubeListBuilder.create()
                        .texOffs(16, 16).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F, none)
                        .texOffs(16, 32).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F, outer),
                PartPose.offset(0.0F, HIP, 0.0F));
        torso.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, none)
                        .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -12.0F, 0.0F));

        PartDefinition armR = torso.addOrReplaceChild("arm_r",
                limb(40, 16, rx, -2.0F, aw, 6.0F, 4.0F, none)
                        .texOffs(40, 32).addBox(rx, -2.0F, -2.0F, aw, 6.0F, 4.0F, outer),
                PartPose.offset(-5.0F, -10.0F, 0.0F));
        armR.addOrReplaceChild("fore_r",
                CubeListBuilder.create()
                        .texOffs(40, 22).addBox(rx, 0.0F, -2.0F, aw, 6.0F, 4.0F, none)
                        .texOffs(40, 38).addBox(rx, 0.0F, -2.0F, aw, 6.0F, 4.0F, outer),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition armL = torso.addOrReplaceChild("arm_l",
                CubeListBuilder.create()
                        .texOffs(32, 48).addBox(lx, -2.0F, -2.0F, aw, 6.0F, 4.0F, none)
                        .texOffs(48, 48).addBox(lx, -2.0F, -2.0F, aw, 6.0F, 4.0F, outer),
                PartPose.offset(5.0F, -10.0F, 0.0F));
        armL.addOrReplaceChild("fore_l",
                CubeListBuilder.create()
                        .texOffs(32, 54).addBox(lx, 0.0F, -2.0F, aw, 6.0F, 4.0F, none)
                        .texOffs(48, 54).addBox(lx, 0.0F, -2.0F, aw, 6.0F, 4.0F, outer),
                PartPose.offset(0.0F, 4.0F, 0.0F));

        PartDefinition legR = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, none)
                        .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, outer),
                PartPose.offset(-1.9F, HIP, 0.0F));
        legR.addOrReplaceChild("shin_r",
                CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, none)
                        .texOffs(0, 38).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, outer),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition legL = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create()
                        .texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, none)
                        .texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, outer),
                PartPose.offset(1.9F, HIP, 0.0F));
        legL.addOrReplaceChild("shin_l",
                CubeListBuilder.create()
                        .texOffs(16, 54).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, none)
                        .texOffs(0, 54).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, outer),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SurvivorRenderState state) {
        super.setupAnim(state);
        float crouch = state.crouch;
        float speed = Math.min(1.0F, state.walkSpeed);
        boolean run = state.sprinting;
        float cycle = state.walkPos * 0.6662F;
        float age = state.ageInTicks;
        float t = state.attack;
        float idle = 1.0F - Math.min(1.0F, speed * 4.0F);
        float DEG = 0.017453292F;
        float PI = (float) Math.PI;

        float hip = HIP + crouch * 3.5F;
        float bob = Math.abs(Mth.cos(cycle)) * speed * (run ? 1.0F : 0.5F);
        this.torso.y = hip - bob;
        this.legR.y = hip;
        this.legL.y = hip;
        this.torso.xRot = crouch * 0.5F + (run ? 0.28F * speed : 0.0F) + ManiacAnim.lean(t, -0.1F, 0.25F)
                + Mth.sin(age * 0.05F) * 0.015F;
        this.torso.yRot = run ? Mth.cos(cycle) * 0.12F * speed : 0.0F;

        this.head.xRot = state.xRot * DEG - this.torso.xRot * 0.7F;
        this.head.yRot = state.yRot * DEG - this.torso.yRot;

        // Legs: swing, knee bend (lifts the foot on the forward swing) and a deep crouch.
        float legSwing = (run ? 1.35F : 0.95F) * speed;
        this.legR.xRot = Mth.cos(cycle) * legSwing - crouch * 0.7F;
        this.legL.xRot = Mth.cos(cycle + PI) * legSwing - crouch * 0.7F;
        float kneeSpeed = speed * (run ? 1.7F : 1.0F);
        float kneeAir = state.airborne ? (state.vy > 0.05F ? 1.1F : 0.4F) : 0.0F;
        this.shinR.xRot = Math.min(2.0F, ManiacAnim.knee(cycle, kneeSpeed, 0.0F, state.airborne, state.vy, false) + crouch * 1.0F);
        this.shinL.xRot = Math.min(2.0F, ManiacAnim.knee(cycle, kneeSpeed, 0.0F, state.airborne, state.vy, true) + crouch * 1.0F);
        if (state.airborne) {
            this.legR.xRot += -0.5F;
            this.legL.xRot += 0.3F;
        }

        // Arms.
        float armAmp = (run ? 1.25F : 0.75F) * speed;
        float swingR = Mth.cos(cycle + PI) * armAmp;
        float swingL = Mth.cos(cycle) * armAmp;
        float sway = Mth.sin(age * 0.06F) * 0.04F * idle;
        float poke = ManiacAnim.armAngle(t, -2.3F, -0.7F);

        float foreRest = -0.15F - 0.35F * speed;
        float foreRunR = run ? -1.15F - 0.45F * (swingR / 1.25F) : foreRest;   // elbows bent, pumping
        float foreRunL = run ? -1.15F - 0.45F * (swingL / 1.25F) : foreRest;
        this.foreR.xRot = Math.min(0.0F, foreRunR) + poke * 0.15F;
        this.foreL.xRot = Math.min(0.0F, foreRunL);
        this.armR.xRot = swingR + poke;
        this.armL.xRot = swingL;
        this.armR.zRot = 0.06F + sway + (run ? 0.1F * speed : 0.0F);
        this.armL.zRot = -0.06F - sway - (run ? 0.1F * speed : 0.0F);
        this.armR.yRot = 0.0F;
        this.armL.yRot = 0.0F;

        if (crouch > 0.01F) {
            // Right hand rests on the right knee, the left arm just hangs.
            this.armR.xRot = Mth.lerp(crouch, this.armR.xRot, -0.65F);
            this.armR.zRot = Mth.lerp(crouch, this.armR.zRot, -0.12F);
            this.foreR.xRot = Mth.lerp(crouch, this.foreR.xRot, -0.25F);
            this.armL.xRot = Mth.lerp(crouch, this.armL.xRot, -0.5F);
            this.foreL.xRot = Mth.lerp(crouch, this.foreL.xRot, -0.2F);
        }
        if (state.airborne && !state.carrying) {
            this.armR.xRot += -0.4F;
            this.armL.xRot += -0.4F;
        }
        if (state.carrying) {
            this.armR.xRot = -1.45F;
            this.armL.xRot = -1.45F;
            this.armR.zRot = -0.15F;
            this.armL.zRot = 0.15F;
            this.foreR.xRot = -0.25F;
            this.foreL.xRot = -0.25F;
        }

        // a lit flashlight is pointed where the player looks
        float aim = state.xRot * DEG;
        if (state.aimRight) {
            this.armR.xRot = -0.35F + aim * 0.7F;
            this.armR.yRot = 0.0F;
            this.armR.zRot = 0.05F;
            this.foreR.xRot = -1.2F + aim * 0.3F;
        }
        if (state.aimLeft) {
            this.armL.xRot = -0.35F + aim * 0.7F;
            this.armL.yRot = 0.0F;
            this.armL.zRot = -0.05F;
            this.foreL.xRot = -1.2F + aim * 0.3F;
        }
    }

    /** Moves the pose to the head, for the headlamp. */
    public void toHead(com.mojang.blaze3d.vertex.PoseStack poseStack) {
        this.torso.translateAndRotate(poseStack);
        this.head.translateAndRotate(poseStack);
    }

    @Override
    public void toHand(boolean left, com.mojang.blaze3d.vertex.PoseStack poseStack) {
        this.torso.translateAndRotate(poseStack);
        ModelPart arm = left ? this.armL : this.armR;
        ModelPart fore = left ? this.foreL : this.foreR;
        arm.translateAndRotate(poseStack);
        fore.translateAndRotate(poseStack);
        HandAnchor.finish(poseStack, 1.0F, 6F / 16.0F);
    }
}

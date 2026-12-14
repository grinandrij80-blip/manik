package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderAvatarEvent;

/** Copies the owner's held items into the render state, and hides the vanilla copies on invisible players. */
public final class HandItems {
    public static void register() {
        RenderAvatarEvent.Pre.BUS.addListener((java.util.function.Predicate<RenderAvatarEvent.Pre>) HandItems::onAvatarPre);
    }

    private static boolean onAvatarPre(RenderAvatarEvent.Pre event) {
        var state = event.getState();
        // Players with a custom body are invisible; the body draws the items itself.
        if (state.isInvisible) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
            state.headItem.clear();
        }
        return false;
    }

    public static void fill(ManiacBodyRenderState state, LivingEntity owner) {
        ItemStack main = owner.getMainHandItem();
        ItemStack off = owner.getOffhandItem();
        boolean rightMain = owner.getMainArm() == HumanoidArm.RIGHT;
        update(state.rightItem, rightMain ? main : off, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, owner);
        update(state.leftItem, rightMain ? off : main, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, owner);
    }

    public static void clear(ManiacBodyRenderState state) {
        state.rightItem.clear();
        state.leftItem.clear();
    }

    private static void update(net.minecraft.client.renderer.item.ItemStackRenderState target, ItemStack stack,
                               ItemDisplayContext context, LivingEntity owner) {
        if (stack.isEmpty()) {
            target.clear();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.getItemModelResolver().updateForTopItem(target, stack, context, mc.level, null, 0);
    }

    private HandItems() {}
}

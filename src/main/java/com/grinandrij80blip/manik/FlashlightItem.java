package com.grinandrij80blip.manik;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Hand flashlight (right click switches it on and off) and the base of the headlamp.
 * The "on" flag lives in custom_model_data, so the item models can show a glowing lens.
 */
public class FlashlightItem extends Item {
    public static final int DURABILITY = 500;

    public FlashlightItem(Properties properties) {
        super(properties);
    }

    public static boolean isOn(ItemStack stack) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data != null && Boolean.TRUE.equals(data.getBoolean(0));
    }

    public static void setOn(ItemStack stack, boolean on) {
        if (isOn(stack) != on) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA,
                    new CustomModelData(List.of(), List.of(on), List.of(), List.of()));
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            boolean on = !isOn(stack);
            setOn(stack, on);
            Sfx.at(player, SoundEvents.LEVER_CLICK, 0.6F, on ? 1.8F : 1.4F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Spending durability must not make the hand bob twice a second. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}

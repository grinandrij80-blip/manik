package com.grinandrij80blip.manik;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Adrenaline syringe: a one-time 3 s burst of speed (x2.5) with half the stamina drain, then 5 s of 10% slowness. */
public final class AdrenalineItem extends Item {
    public static final int USE_TICKS = 12;

    public AdrenalineItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPEAR;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()
                && (!GameConfig.isRunning() || !player.getTags().contains("manik_survivor"))) {
            player.displayClientMessage(Component.literal("Адреналін працює лише на виживших під час раунду."), true);
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
        if (!level.isClientSide() && living instanceof ServerPlayer player) {
            StaminaManager.adrenaline(player);
            Sfx.at(player, net.minecraft.sounds.SoundEvents.HONEY_DRINK, 0.9F, 1.6F);
            Sfx.at(player, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.7F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }
}

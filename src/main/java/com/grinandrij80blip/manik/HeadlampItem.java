package com.grinandrij80blip.manik;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Worn in the helmet slot (right click puts it on); it is lit whenever it is worn. */
public final class HeadlampItem extends FlashlightItem {
    public HeadlampItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // the vanilla behaviour of equippable items: swap with whatever is on the head
        var equippable = player.getItemInHand(hand).get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
        return equippable != null
                ? equippable.swapWithEquipmentSlot(player.getItemInHand(hand), player)
                : InteractionResult.PASS;
    }
}

package com.grinandrij80blip.manik;

import net.minecraft.advancements.criterion.BlockPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.LinkedHashSet;
import java.util.List;

/** Lets a trap item be placed on any block while the player is in adventure mode (without a tooltip line). */
public final class AdventurePlace {
    public static Item.Properties on(Item.Properties properties) {
        return properties
                .component(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(List.of(BlockPredicate.Builder.block().build())))
                .component(DataComponents.TOOLTIP_DISPLAY,
                        new TooltipDisplay(false, new LinkedHashSet<>(List.of(DataComponents.CAN_PLACE_ON))));
    }

    private AdventurePlace() {}
}

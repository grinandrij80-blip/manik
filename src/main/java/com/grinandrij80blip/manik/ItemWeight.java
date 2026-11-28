package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Carry weight of a survivor: every medkit, crowbar and canister slows walking and sprinting by 7.5%,
 * every stun gun and wrench by 5%; nuts and hay weigh nothing. The same percentage times three makes the
 * stamina recharge that much longer.
 */
public final class ItemWeight {
    /** Speed never drops below this share of normal, so a heavy survivor can still move. */
    public static final double MIN_SPEED = 0.4D;

    private static double per(ItemStack s) {
        if (s.isEmpty()) return 0.0D;
        if (s.is(ManikItems.MEDKIT.get()) || s.is(ManikItems.CROWBAR.get()) || s.is(ManikItems.CANISTER.get())) return 0.075D;
        if (s.is(ManikItems.STUN_GUN.get()) || s.is(ManikItems.WRENCH.get())) return 0.05D;
        return 0.0D;
    }

    /** Total weight as a fraction (0.15 = 15%). */
    public static double weight(ServerPlayer player) {
        double sum = 0.0D;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            sum += per(s) * s.getCount();
        }
        return sum;
    }

    public static double speedFactor(ServerPlayer player) {
        return Math.max(MIN_SPEED, 1.0D - weight(player));
    }

    /** Stamina recharge takes this many times longer. */
    public static double staminaSlow(ServerPlayer player) {
        return 1.0D + 3.0D * weight(player);
    }

    private ItemWeight() {}
}

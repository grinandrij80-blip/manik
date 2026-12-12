package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Carry weight of a survivor: every medkit, crowbar and canister slows walking and sprinting by 3.75%,
 * every stun gun and wrench by 2.5%; nuts and hay weigh nothing. The same percentage times three makes the
 * stamina recharge that much longer.
 */
public final class ItemWeight {
    /** Speed never drops below this share of normal, so a heavy survivor can still move. */
    public static final double MIN_SPEED = 0.4D;

    private static boolean enabled = true;
    private static final String FILE = "manik_weight.txt";

    /** The setting is stored in the world folder, so it survives leaving and re-entering the world. */
    public static void load(net.minecraft.server.MinecraftServer server) {
        enabled = true;
        try {
            java.nio.file.Path file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve(FILE);
            if (java.nio.file.Files.exists(file)) enabled = !"off".equals(java.nio.file.Files.readString(file).trim());
        } catch (Exception ignored) {
        }
    }

    private static void save(net.minecraft.server.MinecraftServer server) {
        try {
            java.nio.file.Path file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve(FILE);
            java.nio.file.Files.writeString(file, enabled ? "on" : "off");
        } catch (Exception ignored) {
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
        return net.minecraft.commands.Commands.literal("weight")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                            "Вага предметів: " + (enabled ? "УВІМКНЕНО" : "вимкнено") + ". /weight on або /weight off"), false);
                    return 1;
                })
                .then(net.minecraft.commands.Commands.literal("on").executes(ctx -> {
                    enabled = true;
                    save(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Вагу предметів увімкнено."), true);
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.literal("off").executes(ctx -> {
                    enabled = false;
                    save(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Вагу предметів вимкнено."), true);
                    return 1;
                }));
    }

    private static double per(ItemStack s) {
        if (s.isEmpty()) return 0.0D;
        if (s.is(ManikItems.MEDKIT.get()) || s.is(ManikItems.CROWBAR.get()) || s.is(ManikItems.CANISTER.get())) return 0.0375D;
        if (s.is(ManikItems.STUN_GUN.get()) || s.is(ManikItems.WRENCH.get())) return 0.025D;
        return 0.0D;
    }

    /** Total weight as a fraction (0.15 = 15%). */
    public static double weight(ServerPlayer player) {
        if (!enabled) return 0.0D;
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

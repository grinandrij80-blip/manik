package com.grinandrij80blip.manik;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** /ramki god on|off: item frames cannot be hurt, emptied, rotated or refilled. */
public final class FrameGuard {
    private static final String FILE = "manik_frames_god.txt";
    private static boolean god;
    private static int ticks;

    public static void load(MinecraftServer server) {
        god = WorldSetting.load(server, FILE, false);
    }

    /** Takes an item out of a frame or breaks it by hitting it. */
    public static boolean onAttack(AttackEntityEvent event) {
        return god && event.getTarget() instanceof ItemFrame;
    }

    /** Rotating a frame or putting an item into it. */
    public static boolean onInteract(PlayerInteractEvent.EntityInteract event) {
        return god && event.getTarget() instanceof ItemFrame;
    }

    public static boolean onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        return god && event.getTarget() instanceof ItemFrame;
    }

    /** Invulnerability against everything else (arrows, explosions, mobs); refreshed for new frames too. */
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        if (++ticks % 20 != 0) return;
        apply(event.server());
    }

    private static void apply(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e instanceof ItemFrame && e.isInvulnerable() != god) e.setInvulnerable(god);
            }
        }
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("ramki")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Невразливість рамок: "
                            + (god ? "увімкнена" : "вимкнена") + ". /ramki god on або /ramki god off"), false);
                    return 1;
                })
                .then(Commands.literal("god")
                        .then(Commands.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> set(ctx.getSource(), false))));
    }

    private static int set(CommandSourceStack src, boolean value) {
        god = value;
        WorldSetting.save(src.getServer(), FILE, god);
        apply(src.getServer());
        src.sendSuccess(() -> Component.literal(god
                ? "Рамки невразливі: предмет не можна дістати, повернути чи замінити."
                : "Рамки знову звичайні."), true);
        return 1;
    }

    private FrameGuard() {}
}

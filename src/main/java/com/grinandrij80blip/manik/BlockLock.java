package com.grinandrij80blip.manik;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.level.BlockEvent;

/** /blocks lock | unlock: nobody can break blocks while locked. */
public final class BlockLock {
    private static final String FILE = "manik_blocks_lock.txt";
    private static boolean locked;

    public static void load(net.minecraft.server.MinecraftServer server) {
        locked = WorldSetting.load(server, FILE, false);
    }

    public static boolean isLocked() {
        return locked;
    }

    /** Cancels block breaking for everyone while locked. */
    public static boolean onBlockBreak(BlockEvent.BreakEvent event) {
        return locked;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("blocks")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Ламання блоків: "
                            + (locked ? "ЗАБОРОНЕНО" : "дозволено") + ". /blocks lock або /blocks unlock"), false);
                    return 1;
                })
                .then(Commands.literal("lock").executes(ctx -> {
                    locked = true;
                    WorldSetting.save(ctx.getSource().getServer(), FILE, locked);
                    ctx.getSource().sendSuccess(() -> Component.literal("Ламання блоків заборонено для всіх."), true);
                    return 1;
                }))
                .then(Commands.literal("unlock").executes(ctx -> {
                    locked = false;
                    WorldSetting.save(ctx.getSource().getServer(), FILE, locked);
                    ctx.getSource().sendSuccess(() -> Component.literal("Ламання блоків знову дозволено."), true);
                    return 1;
                }));
    }

    private BlockLock() {}
}

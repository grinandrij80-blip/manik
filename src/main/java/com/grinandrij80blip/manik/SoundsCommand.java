package com.grinandrij80blip.manik;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.event.TickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * /sounds &lt;name&gt; [seconds]: plays a mod sound for you for that long, repeating it if it is shorter.
 * /sounds stop stops it, /sounds lists the names.
 */
public final class SoundsCommand {
    private static final class Job {
        String name;
        long end;
        long next;
    }

    private static final Map<UUID, Job> JOBS = new HashMap<>();

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("sounds")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Звуки: "
                            + String.join(", ", ManikSounds.LENGTHS.keySet())
                            + ". Використання: /sounds <звук> [секунди], /sounds stop"), false);
                    return 1;
                })
                .then(Commands.literal("stop").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    stop(player);
                    ctx.getSource().sendSuccess(() -> Component.literal("Звук зупинено."), false);
                    return 1;
                }))
                .then(Commands.argument("sound", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ManikSounds.LENGTHS.keySet(), builder))
                        .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "sound"), 5))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 600))
                                .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "sound"),
                                        IntegerArgumentType.getInteger(ctx, "seconds")))));
    }

    private static int start(CommandSourceStack source, String name, int seconds) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (ManikSounds.get(name) == null) {
            source.sendFailure(Component.literal("Такого звуку немає. /sounds покаже список."));
            return 0;
        }
        stop(player);
        Job job = new Job();
        job.name = name;
        long now = player.level().getGameTime();
        job.end = now + seconds * 20L;
        job.next = now;
        JOBS.put(player.getUUID(), job);
        source.sendSuccess(() -> Component.literal("Грає «" + name + "» " + seconds + " с (повтор кожні "
                + String.format("%.2f", ManikSounds.LENGTHS.get(name) / 20.0) + " с)."), false);
        return 1;
    }

    private static void stop(ServerPlayer player) {
        Job job = JOBS.remove(player.getUUID());
        if (job != null) {
            player.connection.send(new ClientboundStopSoundPacket(ManikSounds.id(job.name), null));
        }
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        Job job = JOBS.get(player.getUUID());
        if (job == null) return;
        long now = player.level().getGameTime();
        if (now >= job.end) {
            stop(player);
            return;
        }
        if (now >= job.next) {
            SoundEvent sound = ManikSounds.get(job.name);
            Sfx.toPlayer(player, sound, 1.0F, 1.0F);
            job.next = now + ManikSounds.LENGTHS.get(job.name);
        }
    }

    private SoundsCommand() {}
}

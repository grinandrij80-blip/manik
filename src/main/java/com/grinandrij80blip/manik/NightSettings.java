package com.grinandrij80blip.manik;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.TickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * /night: how dark nights are (0 = vanilla, 5 = nearly black away from light) and who is excused.
 * The server decides which level each player gets; the client only draws it.
 */
public final class NightSettings {
    public static final int MAX_LEVEL = 5;
    private static final String FILE = "manik_night.txt";

    private static int level;
    private static boolean maniacsSee;
    private static boolean everyoneSees;
    private static final Set<UUID> PLAYERS_WHO_SEE = new HashSet<>();

    private static int levelFor(ServerPlayer player) {
        if (everyoneSees || PLAYERS_WHO_SEE.contains(player.getUUID())) return 0;
        if (maniacsSee && player.getTags().contains("manik_killer")) return 0;
        return level;
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % 10 == 0) {
            ManikNetwork.sendNight(player, levelFor(player));
        }
    }

    public static void load(MinecraftServer server) {
        level = 0;
        maniacsSee = false;
        everyoneSees = false;
        PLAYERS_WHO_SEE.clear();
        try {
            Path path = server.getWorldPath(LevelResource.ROOT).resolve(FILE);
            if (!Files.exists(path)) return;
            for (String line : Files.readAllLines(path)) {
                String[] parts = line.trim().split("=", 2);
                if (parts.length != 2) continue;
                switch (parts[0]) {
                    case "level" -> level = Math.max(0, Math.min(MAX_LEVEL, Integer.parseInt(parts[1])));
                    case "maniac" -> maniacsSee = "on".equals(parts[1]);
                    case "players" -> everyoneSees = "on".equals(parts[1]);
                    case "player" -> PLAYERS_WHO_SEE.add(UUID.fromString(parts[1]));
                    default -> { }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save(MinecraftServer server) {
        StringBuilder text = new StringBuilder()
                .append("level=").append(level).append('\n')
                .append("maniac=").append(maniacsSee ? "on" : "off").append('\n')
                .append("players=").append(everyoneSees ? "on" : "off").append('\n');
        for (UUID id : PLAYERS_WHO_SEE) text.append("player=").append(id).append('\n');
        try {
            Files.writeString(server.getWorldPath(LevelResource.ROOT).resolve(FILE), text.toString());
        } catch (Exception ignored) {
        }
    }

    /** Saves, sends the new level to everybody at once and reports the change. */
    private static int changed(CommandSourceStack source, String message) {
        MinecraftServer server = source.getServer();
        save(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) ManikNetwork.sendNight(p, levelFor(p));
        source.sendSuccess(() -> Component.literal(message), true);
        return 1;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("night")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Ніч: рівень " + level
                            + ". Маніяки бачать як 0: " + (maniacsSee ? "так" : "ні")
                            + ". Усі гравці бачать як 0: " + (everyoneSees ? "так" : "ні")
                            + ". Окремих гравців із доступом: " + PLAYERS_WHO_SEE.size()
                            + ". Команди: /night level 0-5, /night maniac on|off, /night players on|off, "
                            + "/night player <нік> on|off"), false);
                    return 1;
                })
                .then(Commands.literal("level")
                        .then(Commands.argument("number", IntegerArgumentType.integer(0, MAX_LEVEL))
                                .executes(ctx -> {
                                    level = IntegerArgumentType.getInteger(ctx, "number");
                                    return changed(ctx.getSource(), "Рівень темряви вночі: " + level);
                                })))
                .then(maniacs("maniac"))
                .then(maniacs("maniak"))
                .then(Commands.literal("players")
                        .then(Commands.literal("on").executes(ctx -> everyone(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> everyone(ctx.getSource(), false))))
                .then(Commands.literal("player")
                        .then(Commands.argument("name", EntityArgument.player())
                                .then(Commands.literal("on").executes(ctx ->
                                        one(ctx.getSource(), EntityArgument.getPlayer(ctx, "name"), true)))
                                .then(Commands.literal("off").executes(ctx ->
                                        one(ctx.getSource(), EntityArgument.getPlayer(ctx, "name"), false)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> maniacs(String name) {
        return Commands.literal(name)
                .then(Commands.literal("on").executes(ctx -> {
                    maniacsSee = true;
                    return changed(ctx.getSource(), "Маніяки бачать ніч як на рівні 0.");
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    maniacsSee = false;
                    return changed(ctx.getSource(), "Маніяки бачать ніч, як усі.");
                }));
    }

    private static int everyone(CommandSourceStack source, boolean value) {
        everyoneSees = value;
        return changed(source, value ? "Усі гравці бачать ніч як на рівні 0."
                : "Загальний доступ вимкнено.");
    }

    private static int one(CommandSourceStack source, ServerPlayer target, boolean value) {
        if (value) PLAYERS_WHO_SEE.add(target.getUUID());
        else PLAYERS_WHO_SEE.remove(target.getUUID());
        String name = target.getName().getString();
        return changed(source, value ? name + " бачить ніч як на рівні 0."
                : "Особистий доступ " + name + " прибрано.");
    }

    private NightSettings() {}
}

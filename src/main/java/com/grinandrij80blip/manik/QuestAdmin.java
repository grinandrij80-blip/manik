package com.grinandrij80blip.manik;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** The only person (besides the console) who may manage quests. Set with /admin by a server operator. */
public final class QuestAdmin {
    private static final String FILE = "manik_admin.txt";
    private static UUID admin;

    public static void load(MinecraftServer server) {
        admin = null;
        try {
            Path path = server.getWorldPath(LevelResource.ROOT).resolve(FILE);
            if (Files.exists(path)) admin = UUID.fromString(Files.readString(path).trim());
        } catch (Exception ignored) {
        }
    }

    private static void save(MinecraftServer server) {
        try {
            Path path = server.getWorldPath(LevelResource.ROOT).resolve(FILE);
            if (admin == null) Files.deleteIfExists(path);
            else Files.writeString(path, admin.toString());
        } catch (Exception ignored) {
        }
    }

    /** Console and command blocks always may; a player only when he is the admin. */
    public static boolean canUse(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return true;
        return admin != null && admin.equals(player.getUUID());
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("admin")
                .requires(src -> !(src.getEntity() instanceof ServerPlayer) || Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(src))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    admin = player.getUUID();
                    save(ctx.getSource().getServer());
                    ctx.getSource().getServer().getCommands().sendCommands(player);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Тепер ти адміністратор квестів. Команда: /quest"), false);
                    return 1;
                })
                .then(Commands.literal("clear").executes(ctx -> {
                    admin = null;
                    save(ctx.getSource().getServer());
                    for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                        ctx.getSource().getServer().getCommands().sendCommands(p);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("Адміністратора квестів знято."), false);
                    return 1;
                }));
    }

    private QuestAdmin() {}
}

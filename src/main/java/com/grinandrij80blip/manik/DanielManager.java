package com.grinandrij80blip.manik;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * /daniel on|off: a joke. Faces, sun and moon, generators and the inventory background show a photo.
 * The photo is never part of the mod: it is read from daniel.png next to the world folder (or inside it)
 * and sent to the clients, which draw it.
 */
public final class DanielManager {
    private static final String FILE = "manik_daniel.txt";
    private static final int CHUNK = 30000;
    private static boolean on;
    private static byte[] photo;

    public static void load(MinecraftServer server) {
        on = WorldSetting.load(server, FILE, false);
        loadPhoto(server);
    }

    private static Path find(MinecraftServer server) {
        Path world = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        for (Path p : new Path[]{world.resolve("daniel.png"),
                world.getParent() == null ? world.resolve("daniel.png") : world.getParent().resolve("daniel.png")}) {
            if (Files.exists(p)) return p;
        }
        return null;
    }

    /** Reads daniel.png, crops it to a square and scales it to 256x256. */
    private static boolean loadPhoto(MinecraftServer server) {
        photo = null;
        try {
            Path path = find(server);
            if (path == null) return false;
            BufferedImage src = javax.imageio.ImageIO.read(path.toFile());
            if (src == null) return false;
            int size = Math.min(src.getWidth(), src.getHeight());
            int x = (src.getWidth() - size) / 2;
            int y = (src.getHeight() - size) / 3;
            BufferedImage out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            var g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src.getSubimage(x, y, size, size), 0, 0, 256, 256, null);
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(out, "png", bytes);
            photo = bytes.toByteArray();
            return true;
        } catch (Throwable ignored) {
            photo = null;
            return false;
        }
    }

    private static void sendPhoto(ServerPlayer player) {
        if (photo == null) return;
        int total = (photo.length + CHUNK - 1) / CHUNK;
        for (int i = 0; i < total; i++) {
            byte[] part = Arrays.copyOfRange(photo, i * CHUNK, Math.min(photo.length, (i + 1) * CHUNK));
            ManikNetwork.sendDanielPhoto(player, i, total, part);
        }
    }

    public static void onLogin(ServerPlayer player) {
        sendPhoto(player);
        ManikNetwork.sendDanielState(player, on && photo != null);
    }

    private static int set(CommandSourceStack src, boolean value) {
        MinecraftServer server = src.getServer();
        if (value && !loadPhoto(server)) {
            src.sendFailure(Component.literal("Нема файлу daniel.png. Поклади фото в папку сервера (де лежить папка світу) "
                    + "або в саму папку світу під назвою daniel.png і повтори."));
            return 0;
        }
        on = value;
        WorldSetting.save(server, FILE, on);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (on) sendPhoto(p);
            ManikNetwork.sendDanielState(p, on);
        }
        src.sendSuccess(() -> Component.literal("Даніель: " + (on ? "УВІМКНЕНО" : "вимкнено")), true);
        return 1;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("daniel")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Даніель: " + (on ? "УВІМКНЕНО" : "вимкнено")
                            + ". /daniel on або /daniel off"), false);
                    return 1;
                })
                .then(Commands.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                .then(Commands.literal("off").executes(ctx -> set(ctx.getSource(), false)));
    }

    private DanielManager() {}
}

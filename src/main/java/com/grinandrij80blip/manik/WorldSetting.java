package com.grinandrij80blip.manik;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

/** An on/off setting kept in a small file of the world folder, so it survives a server restart. */
public final class WorldSetting {
    public static boolean load(MinecraftServer server, String file, boolean fallback) {
        try {
            Path path = server.getWorldPath(LevelResource.ROOT).resolve(file);
            if (Files.exists(path)) return "on".equals(Files.readString(path).trim());
        } catch (Exception ignored) {
        }
        return fallback;
    }

    public static void save(MinecraftServer server, String file, boolean value) {
        try {
            Files.writeString(server.getWorldPath(LevelResource.ROOT).resolve(file), value ? "on" : "off");
        } catch (Exception ignored) {
        }
    }

    private WorldSetting() {}
}

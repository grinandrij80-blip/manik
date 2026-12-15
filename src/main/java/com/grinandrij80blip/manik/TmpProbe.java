package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;

public final class TmpProbe {
    private static int ticks;
    private static final int[] LEVELS = {0, 1, 3, 5};
    public static void register() {
        net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(e -> tick());
    }
    private static void cmd(MinecraftServer server, String... commands) {
        server.execute(() -> {
            for (String c : commands) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
        });
    }
    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        MinecraftServer server = mc.getSingleplayerServer();
        ticks++;
        if (ticks == 40) {
            mc.options.hideGui = true;
            cmd(server, "time set midnight", "weather clear", "gamemode creative @a", "tp @a 0.5 -60 0.5 0 8",
                    "fill -20 -60 14 20 -56 14 minecraft:stone_bricks", "setblock -4 -60 8 minecraft:torch",
                    "setblock 7 -60 13 minecraft:torch");
        }
        for (int i = 0; i < LEVELS.length; i++) {
            int at = 100 + i * 80;
            if (ticks == at) cmd(server, "night level " + LEVELS[i], "time set midnight");
            if (ticks == at + 60) {
                System.out.println("PROBE shot level " + LEVELS[i] + " gamma=" + mc.options.gamma().get()
                        + " packs=" + mc.getResourcePackRepository().getSelectedIds() + " time=" + mc.level.getDayTime());
                Screenshot.grab(mc.gameDirectory, "level" + LEVELS[i] + ".png", mc.getMainRenderTarget(), 1, c -> {});
            }
        }
        int extra = 100 + LEVELS.length * 80;
        if (ticks == extra) {
            mc.options.hideGui = false;
            cmd(server, "item replace entity @a weapon.mainhand with manik:flashlight[custom_model_data={flags:[true]}]",
                    "item replace entity @a armor.head with manik:headlamp");
        }
        if (ticks == extra + 80) Screenshot.grab(mc.gameDirectory, "level9lamps.png", mc.getMainRenderTarget(), 1, c -> {});
        if (ticks == extra + 100) mc.stop();
    }
}

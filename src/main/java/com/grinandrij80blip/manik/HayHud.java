package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;

/** Joke effect: straw flies across the screen for a few seconds after a hay bundle hit. */
public final class HayHud {
    private static long startNanos;
    private static float lengthTicks;
    private static boolean running;

    public static void register() {
        AddGuiOverlayLayersEvent.BUS.addListener(event ->
                event.getLayeredDraw().add(Identifier.parse("manik:hay_hud"), HayHud::render));
    }

    public static void start(int ticks) {
        lengthTicks = Math.max(20, ticks);
        startNanos = System.nanoTime();
        running = true;
    }

    private static void render(GuiGraphics g, net.minecraft.client.DeltaTracker deltaTracker) {
        if (!running) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) { running = false; return; }
        float t = (System.nanoTime() - startNanos) / 50_000_000.0F;
        if (t > lengthTicks) { running = false; return; }
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        float fade = Math.min(1.0F, Math.min(t / 4.0F, (lengthTicks - t) / 10.0F));
        int a = Math.round(235 * fade);
        for (int i = 0; i < 175; i++) {
            long seed = i * 7919L + 13;
            float sx = ((seed * 31) % 1000) / 1000.0F;
            float sy = ((seed * 17) % 1000) / 1000.0F;
            float speed = 0.012F + ((seed * 13) % 100) / 100.0F * 0.02F;
            float dir = (i % 2 == 0) ? 1.0F : -1.0F;
            float x = ((sx + dir * t * speed) % 1.0F + 1.0F) % 1.0F * (w + 40) - 20;
            float y = ((sy + t * speed * 0.6F + 0.15F * (float) Math.sin(t * 0.2F + i)) % 1.0F + 1.0F) % 1.0F * (h + 20) - 10;
            int len = 6 + (int) (seed % 9);
            int rgb = i % 3 == 0 ? 0xE8C040 : i % 3 == 1 ? 0xC89A28 : 0xF5DC7A;
            int col = (a << 24) | rgb;
            boolean vertical = (i % 4) < 2;
            int ix = (int) x, iy = (int) y;
            if (vertical) g.fill(ix, iy, ix + 2, iy + len, col);
            else g.fill(ix, iy, ix + len, iy + 2, col);
            if (i % 5 == 0) g.fill(ix, iy, ix + 5, iy + 5, col);
        }
    }

    private HayHud() {}
}

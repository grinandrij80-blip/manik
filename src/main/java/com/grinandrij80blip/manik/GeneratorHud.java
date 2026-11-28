package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;

/** Top-centre pop-up shown to everyone when a generator is repaired: icon, title and "done/required". */
public final class GeneratorHud {
    private static final float LENGTH = 90.0F;
    private static long startNanos;
    private static int done, required;
    private static boolean running;

    public static void register() {
        AddGuiOverlayLayersEvent.BUS.addListener(event ->
                event.getLayeredDraw().add(Identifier.parse("manik:generator_hud"), GeneratorHud::render));
    }

    public static void start(int value) {
        done = value / 1000;
        required = value % 1000;
        startNanos = System.nanoTime();
        running = true;
    }

    private static void px(GuiGraphics g, int x, int y, int w, int h, int rgb, int a) {
        g.fill(x, y, x + w, y + h, (a << 24) | rgb);
    }

    private static void render(GuiGraphics g, net.minecraft.client.DeltaTracker dt) {
        if (!running) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) { running = false; return; }
        float t = (System.nanoTime() - startNanos) / 50_000_000.0F;
        if (t > LENGTH) { running = false; return; }
        float fade = Math.min(1.0F, Math.min(t / 6.0F, (LENGTH - t) / 10.0F));
        float slide = 1.0F - Math.min(1.0F, t / 6.0F);
        int a = Math.round(255 * fade);
        int w = mc.getWindow().getGuiScaledWidth();
        int cx = w / 2;
        int top = 8 - Math.round(slide * 20);
        // Panel
        int pw = 150, ph = 34;
        int x0 = cx - pw / 2;
        px(g, x0 - 1, top - 1, pw + 2, ph + 2, 0xE8B830, Math.round(a * 0.9F));
        px(g, x0, top, pw, ph, 0x15171B, Math.round(a * 0.88F));
        // Icon: generator block with lightning bolt
        int ix = x0 + 5, iy = top + 5;
        px(g, ix, iy + 4, 24, 20, 0x5A6068, a);
        px(g, ix + 1, iy + 5, 22, 18, 0x7C838C, a);
        px(g, ix + 3, iy + 7, 18, 4, 0x3A3F45, a);
        px(g, ix + 3, iy + 20, 5, 4, 0x2A2D31, a);
        px(g, ix + 16, iy + 20, 5, 4, 0x2A2D31, a);
        px(g, ix + 8, iy, 8, 4, 0x2A2D31, a); // exhaust
        float pulse = 0.75F + 0.25F * (float) Math.sin(t * 0.5F);
        int glow = Math.round(a * pulse);
        px(g, ix + 12, iy + 9, 4, 3, 0xFFE24A, glow);
        px(g, ix + 9, iy + 12, 6, 3, 0xFFE24A, glow);
        px(g, ix + 9, iy + 15, 4, 3, 0xFFE24A, glow);
        px(g, ix + 7, iy + 18, 3, 3, 0xFFE24A, glow);
        // Text
        var font = mc.font;
        g.drawString(font, "Генератор полагоджено", x0 + 36, top + 8, (a << 24) | 0xFFFFFF, false);
        String count = done + "/" + required;
        g.drawString(font, "Полагоджено: " + count, x0 + 36, top + 21, (a << 24) | 0x9AA0A8, false);
    }

    private GeneratorHud() {}
}

package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 10-second choice between the two maniacs, shown as two rectangular cards. */
public final class ManiacSelectScreen extends Screen {
    private static final String[][] INFO = {
            {"НЕКРОМАНТ", "Спо1: Ривок — швидкість, стрибок", "Спо2: Око — сліпота виживших", "Зброя: Ніж некроманта", "Пастки: Капкан, розтяжка"},
            {"КЛОУН", "Спо1: Невидимість до удару", "Спо2: Коробка з сюрпризом", "Зброя: Циркова кувалда", "Пастки: Капкан, рука"},
            {"БДЖОЛЯР", "Спо1: Крила — політ 3 с", "Спо2: Бджолині посланці", "Зброя: Дмухалка диму", "Пастки: Капкан, міні-вулик"},
            {"ПАДШИЙ АНГЕЛ", "Спо1: ???", "Спо2: ???", "Зброя: ???", "Пастки: ???"},
    };
    private static final int[] ACCENT = {0xC21B1B, 0xB0388C, 0xE6B93A, 0x666666};
    private static final int COUNT = 4;
    /** The fallen angel is not selectable yet. */
    private static final int LOCKED = 3;

    /** Client-side memory of the lever (server default is the new models). */
    private static boolean oldModels = false;
    private Button styleButton;

    private final long startNanos = System.nanoTime();
    private final int totalTicks;

    public ManiacSelectScreen(int totalTicks) {
        super(Component.literal("Вибір маніяка"));
        this.totalTicks = Math.max(20, totalTicks);
    }

    private int cardW() { return Math.min(150, (this.width - 14 - (COUNT - 1) * 6) / COUNT); }
    private int cardH() { return Math.min(this.height - 70, 230); }
    private int cardX(int i) { return this.width / 2 - (COUNT * cardW() + (COUNT - 1) * 6) / 2 + i * (cardW() + 6); }
    private int cardY() { return (this.height - cardH()) / 2 + 8; }

    @Override
    protected void init() {
        for (int i = 0; i < COUNT; i++) {
            final int type = i;
            Button button = Button.builder(Component.literal(i == LOCKED ? "ПІЗНІШЕ" : "ОБРАТИ"), b -> choose(type))
                    .bounds(cardX(i) + 8, cardY() + cardH() - 26, cardW() - 16, 20).build();
            button.active = i != LOCKED;
            this.addRenderableWidget(button);
        }
        styleButton = Button.builder(styleLabel(), b -> {
            oldModels = !oldModels;
            ManikNetwork.sendManiacChoice(oldModels ? ManiacSelection.STYLE_OLD : ManiacSelection.STYLE_NEW);
            b.setMessage(styleLabel());
        }).bounds(30, 6, 140, 20).build();
        this.addRenderableWidget(styleButton);
    }

    private static Component styleLabel() {
        return Component.literal("Моделі: " + (oldModels ? "СТАРІ" : "НОВІ") + "  (перемкнути)");
    }

    /** Secret: Z picks the fallen angel even though its card is locked. */
    @Override
    public void tick() {
        super.tick();
        if (com.mojang.blaze3d.platform.InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), 90)) {
            choose(LOCKED, true);
        }
    }

    private void choose(int type) {
        choose(type, false);
    }

    private void choose(int type, boolean secret) {
        if (type == LOCKED && !secret) return;
        ManikNetwork.sendManiacChoice(type);
        this.onClose();
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float t = (System.nanoTime() - startNanos) / 50_000_000.0F;
        g.fill(0, 0, this.width, this.height, 0xE6060306);
        Minecraft mc = Minecraft.getInstance();
        String title = "ОБЕРИ СВОГО МАНІЯКА";
        g.drawString(mc.font, title, (this.width - mc.font.width(title)) / 2, cardY() - 18, 0xFFFFFFFF);

        for (int i = 0; i < COUNT; i++) {
            int x = cardX(i), y = cardY(), w = cardW(), h = cardH();
            int accent = ACCENT[i];
            g.fill(x, y, x + w, y + h, 0xF0120A0E);
            g.fill(x, y, x + w, y + 3, 0xFF000000 | accent);
            g.fill(x, y + h - 3, x + w, y + h, 0xFF000000 | accent);
            g.fill(x, y, x + 3, y + h, 0xFF000000 | accent);
            g.fill(x + w - 3, y, x + w, y + h, 0xFF000000 | accent);
            g.fill(x + 7, y + 7, x + w - 7, y + 8, 0x66000000 | accent);

            // "rotating" portrait: slow sway and squash like a turntable
            float sway = (float) Math.sin(t * 0.08F + i);
            float u = Math.max(1.5F, Math.min(Math.min(5.0F, h / 55.0F), (w - 26) / 19.0F));
            int cx = x + w / 2 + Math.round(sway * 6.0F);
            int cy = y + 12 + Math.round(11 * u);
            g.fill(x + 12, y + 12, x + w - 12, y + 12 + Math.round(23 * u), 0xFF1A1014);
            float squash = 1.0F - 0.04F * Math.abs(sway);
            if (i == 0) {
                ManiacArt.bruteFace(g, cx, cy, u * squash, 0.55F + 0.45F * (float) Math.abs(Math.sin(t * 0.2F)));
            } else if (i == 1) {
                ManiacArt.clownFace(g, cx, cy, u * 0.95F * squash, 1.0F);
            } else if (i == 2) {
                ManiacArt.beeFace(g, cx, cy, u * 0.9F * squash, 1.0F);
            } else {
                ManiacArt.angelFace(g, cx, cy, u * 0.9F * squash, 0.45F);
            }

            int ty = y + 12 + Math.round(23 * u) + 8;
            g.drawString(mc.font, INFO[i][0], x + (w - mc.font.width(INFO[i][0])) / 2, ty, 0xFF000000 | accent);
            int ly = ty + 10;
            for (int k = 1; k < INFO[i].length; k++) {
                String line = INFO[i][k].replace("Спо1", "Способка 1").replace("Спо2", "Способка 2");
                for (var seq : mc.font.split(Component.literal(line), w - 16)) {
                    g.drawString(mc.font, seq, x + 8, ly, i == LOCKED ? 0xFF888080 : 0xFFD8D0D0);
                    ly += 10;
                }
                ly += 2;
            }
            if (i == LOCKED) g.fill(x, y, x + w, y + h, 0x66000000);
        }

        float left = Math.max(0.0F, 1.0F - t / totalTicks);
        int bw = this.width / 2;
        int bx = (this.width - bw) / 2;
        int by = cardY() + cardH() + 10;
        g.fill(bx, by, bx + bw, by + 5, 0xFF2A2A2A);
        g.fill(bx, by, bx + Math.round(bw * left), by + 5, 0xFFE6B93A);
        // lever next to the model-style button: handle up = new models, down = old
        int lx = 16, ly = 16;
        g.fill(lx - 6, ly + 4, lx + 6, ly + 8, 0xFF3A3A3A);
        g.fill(lx - 1, oldModels ? ly : ly - 10, lx + 1, ly + 4, 0xFFB0B0B0);
        g.fill(lx - 3, (oldModels ? ly : ly - 10) - 3, lx + 3, (oldModels ? ly : ly - 10) + 1, oldModels ? 0xFF888888 : 0xFFE6B93A);
        String hint = "Не обереш — вибір випаде випадково";
        g.drawString(mc.font, hint, (this.width - mc.font.width(hint)) / 2, by + 9, 0xFFAAAAAA);
    }
}

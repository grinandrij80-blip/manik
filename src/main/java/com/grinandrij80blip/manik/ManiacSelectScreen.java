package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Maniac choice shown right after the round has started (survivors are already running).
 * Click a maniac card to choose: hovered cards grow smoothly, cards fly in one after another,
 * the chosen card pops while the others dim.
 */
public final class ManiacSelectScreen extends Screen {
    private static final String[][] INFO = {
            {"НЕКРОМАНТ", "Спо1: Ривок — швидкість, стрибок", "Спо2: Око — сліпота виживших", "Зброя: Ніж некроманта", "Пастки: Капкан, розтяжка"},
            {"КЛОУН", "Спо1: Невидимість до удару", "Спо2: Коробка з сюрпризом", "Зброя: Циркова кувалда", "Пастки: Капкан, рука"},
            {"БДЖОЛЯР", "Спо1: Крила — політ 3 с", "Спо2: Бджолині посланці", "Зброя: Дмухалка диму", "Пастки: Капкан, міні-вулик"},
            {"ПАДШИЙ АНГЕЛ", "Політ: 2,5 с, відновлюється за 4 с", "Зброя: Лук з пір'я (лише в польоті)", "Свічка: воскрешає й палить", "Невисокий і швидко літає"},
    };
    private static final int[] ACCENT = {0xC21B1B, 0xB0388C, 0xE6B93A, 0x8C8CB0};
    private static final int COUNT = 4;
    private static final long FLY_IN_MS = 420, STAGGER_MS = 90, CHOSEN_MS = 450;

    /** Client-side memory of the lever (server default is the new models). */
    private static boolean oldModels = false;

    private final long openedAt = System.currentTimeMillis();
    private final long startNanos = System.nanoTime();
    private final int totalTicks;
    private final float[] hover = new float[COUNT];
    private int chosen = -1;
    private long chosenAt;
    private long lastFrame = System.currentTimeMillis();

    public ManiacSelectScreen(int totalTicks) {
        super(Component.literal("Вибір маніяка"));
        this.totalTicks = Math.max(20, totalTicks);
    }

    private int cardW() { return Math.min(150, (this.width - 14 - (COUNT - 1) * 6) / COUNT); }
    private int cardH() { return Math.min(this.height - 90, 230); }
    private int cardX(int i) { return this.width / 2 - (COUNT * cardW() + (COUNT - 1) * 6) / 2 + i * (cardW() + 6); }
    private int cardY() { return (this.height - cardH()) / 2 + 8; }

    @Override
    protected void init() {
        // Invisible buttons covering each whole card: clicking the card (or its icon) chooses it.
        for (int i = 0; i < COUNT; i++) {
            final int type = i;
            Button button = Button.builder(Component.empty(), b -> choose(type))
                    .bounds(cardX(i), cardY(), cardW(), cardH()).build();
            button.setAlpha(0.0F);
            this.addRenderableWidget(button);
        }
        Button style = Button.builder(styleLabel(), b -> {
            oldModels = !oldModels;
            ManikNetwork.sendManiacChoice(oldModels ? ManiacSelection.STYLE_OLD : ManiacSelection.STYLE_NEW);
            b.setMessage(styleLabel());
        }).bounds(30, 6, 140, 20).build();
        this.addRenderableWidget(style);
    }

    private static Component styleLabel() {
        return Component.literal("Моделі: " + (oldModels ? "СТАРІ" : "НОВІ") + "  (перемкнути)");
    }

    private void choose(int type) {
        if (chosen >= 0) return;
        chosen = type;
        chosenAt = System.currentTimeMillis();
        ManikNetwork.sendManiacChoice(type);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2F));
    }

    @Override
    public void tick() {
        if (chosen >= 0 && System.currentTimeMillis() - chosenAt > CHOSEN_MS + 80) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean isPauseScreen() { return false; }

    private static float ease(float x) {
        x = Math.max(0.0F, Math.min(1.0F, x));
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }

    private static int col(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        float t = (System.nanoTime() - startNanos) / 50_000_000.0F;
        float open = ease((now - openedAt) / 300.0F);

        g.fill(0, 0, this.width, this.height, col(0x060306, 0.9F * open));
        // slow drifting embers
        for (int k = 0; k < 28; k++) {
            float sp = 0.25F + (k % 5) * 0.12F;
            float ex = (k * 97 % this.width) + (float) Math.sin(t * 0.03F + k) * 12.0F;
            float ey = this.height - ((t * sp * 2.0F + k * 41) % (this.height + 20));
            int size = 1 + k % 2;
            g.fill(Math.round(ex), Math.round(ey), Math.round(ex) + size, Math.round(ey) + size,
                    col(ACCENT[k % COUNT], 0.35F * open));
        }

        String title = "ОБЕРИ СВОГО МАНІЯКА";
        g.pose().pushMatrix();
        g.pose().translate(this.width / 2.0F, cardY() - 26 + (1.0F - open) * -10.0F);
        g.pose().scale(1.5F, 1.5F);
        g.drawString(mc.font, title, -mc.font.width(title) / 2, 0, col(0xFFFFFF, open));
        g.pose().popMatrix();
        int ruleW = Math.round(mc.font.width(title) * 1.5F * open);
        g.fill(this.width / 2 - ruleW / 2, cardY() - 11, this.width / 2 + ruleW / 2, cardY() - 10, col(0xE6B93A, 0.9F * open));

        for (int i = 0; i < COUNT; i++) {
            int x = cardX(i), y = cardY(), w = cardW(), h = cardH();
            boolean over = chosen < 0 && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
            hover[i] += ((over ? 1.0F : 0.0F) - hover[i]) * Math.min(1.0F, dt * 14.0F);

            float fly = ease((now - openedAt - 150 - i * STAGGER_MS) / (float) FLY_IN_MS);
            if (fly <= 0.0F) continue;
            float pop = 0.0F, dim = 0.0F;
            if (chosen >= 0) {
                float ct = ease((now - chosenAt) / (float) CHOSEN_MS);
                if (i == chosen) pop = 0.10F * ct; else dim = 0.6F * ct;
            }
            float scale = (0.88F + 0.12F * fly) * (1.0F + 0.08F * hover[i] + pop);
            float cx = x + w / 2.0F, cy = y + h / 2.0F + (1.0F - fly) * 34.0F;
            int accent = ACCENT[i];
            float h01 = hover[i];

            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().scale(scale, scale);
            g.pose().translate(-w / 2.0F, -h / 2.0F);
            // glow behind a hovered card
            if (h01 > 0.02F) {
                for (int r = 5; r >= 1; r--) {
                    g.fill(-r * 2, -r * 2, w + r * 2, h + r * 2, col(accent, 0.05F * h01 * (6 - r) / 3.0F));
                }
            }
            g.fill(0, 0, w, h, col(0x120A0E, 0.94F * fly));
            float bright = 0.75F + 0.25F * h01 + (i == chosen ? 0.25F : 0.0F);
            g.fill(0, 0, w, 3, col(accent, bright * fly));
            g.fill(0, h - 3, w, h, col(accent, bright * fly));
            g.fill(0, 0, 3, h, col(accent, bright * fly));
            g.fill(w - 3, 0, w, h, col(accent, bright * fly));
            g.fill(7, 7, w - 7, 8, col(accent, 0.4F * fly));

            float sway = (float) Math.sin(t * 0.08F + i);
            float u = Math.max(1.5F, Math.min(Math.min(5.0F, h / 55.0F), (w - 26) / 19.0F));
            int px = w / 2 + Math.round(sway * (4.0F + 4.0F * h01));
            int py = 12 + Math.round(11 * u);
            g.fill(12, 12, w - 12, 12 + Math.round(23 * u), col(0x1A1014, fly));
            float squash = 1.0F - 0.04F * Math.abs(sway);
            if (fly > 0.35F) {
                // portraits are drawn at full strength; brighter and livelier when hovered
                if (i == 0) {
                    ManiacArt.bruteFace(g, px, py, u * squash, 0.55F + 0.45F * (float) Math.abs(Math.sin(t * (0.2F + 0.2F * h01))));
                } else if (i == 1) {
                    ManiacArt.clownFace(g, px, py, u * 0.95F * squash, 1.0F);
                } else if (i == 2) {
                    ManiacArt.beeFace(g, px, py, u * 0.9F * squash, 1.0F);
                } else {
                    ManiacArt.angelFace(g, px, py, u * 0.9F * squash, 0.45F + 0.3F * h01);
                }
            }

            int ty = 12 + Math.round(23 * u) + 8;
            g.drawString(mc.font, INFO[i][0], (w - mc.font.width(INFO[i][0])) / 2, ty, col(accent, fly));
            int ly = ty + 10;
            for (int k = 1; k < INFO[i].length; k++) {
                String line = INFO[i][k].replace("Спо1", "Способка 1").replace("Спо2", "Способка 2");
                for (var seq : mc.font.split(Component.literal(line), w - 16)) {
                    g.drawString(mc.font, seq, 8, ly, col(0xD8D0D0, fly));
                    ly += 10;
                }
                ly += 2;
            }
            // call to action at the bottom of the card
            String cta = i == chosen ? "ОБРАНО" : "ОБРАТИ";
            int cw = mc.font.width(cta);
            g.fill(8, h - 26, w - 8, h - 8, col(accent, (0.15F + 0.45F * h01 + (i == chosen ? 0.4F : 0.0F)) * fly));
            g.drawString(mc.font, cta, (w - cw) / 2, h - 21, col(0xFFFFFF, fly));
            if (dim > 0.0F) g.fill(0, 0, w, h, col(0x000000, dim));
            g.pose().popMatrix();
        }

        float left = Math.max(0.0F, 1.0F - t / totalTicks);
        int bw = this.width / 2;
        int bx = (this.width - bw) / 2;
        int by = cardY() + cardH() + 14;
        g.fill(bx, by, bx + bw, by + 5, col(0x2A2A2A, open));
        int fillW = Math.round(bw * left);
        g.fill(bx, by, bx + fillW, by + 5, col(left < 0.3F ? 0xE04040 : 0xE6B93A, open));
        // lever next to the model-style button: handle up = new models, down = old
        int lx = 16, lyy = 16;
        g.fill(lx - 6, lyy + 4, lx + 6, lyy + 8, 0xFF3A3A3A);
        g.fill(lx - 1, oldModels ? lyy : lyy - 10, lx + 1, lyy + 4, 0xFFB0B0B0);
        g.fill(lx - 3, (oldModels ? lyy : lyy - 10) - 3, lx + 3, (oldModels ? lyy : lyy - 10) + 1, oldModels ? 0xFF888888 : 0xFFE6B93A);
        String hint = "Клікни на маніяка, щоб обрати. Не обереш: вибір випаде випадково";
        g.drawString(mc.font, hint, (this.width - mc.font.width(hint)) / 2, by + 10, col(0xAAAAAA, open));
    }
}

package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The quest menu opened with J: animated open and close, cards with progress bars, smooth scrolling. */
public final class QuestScreen extends Screen {
    private static final long OPEN_MS = 380, CLOSE_MS = 260, CARD_DELAY_MS = 70, CARD_FADE_MS = 300;

    private final long openedAt = System.currentTimeMillis();
    private long closingAt = -1;
    private float scroll, scrollTarget;
    private int contentHeight;

    public QuestScreen() {
        super(Component.literal("Квести"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        if (closingAt < 0) closingAt = System.currentTimeMillis();
    }

    @Override
    public void tick() {
        if (closingAt >= 0 && System.currentTimeMillis() - closingAt >= CLOSE_MS) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float max = Math.max(0, contentHeight - (this.height - 90));
        scrollTarget = Math.max(0, Math.min(max, scrollTarget - (float) scrollY * 24));
        return true;
    }

    private static float ease(float x) {
        x = Math.max(0.0F, Math.min(1.0F, x));
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }

    private static int col(int rgb, float alpha) {
        int a = Math.max(5, Math.min(255, Math.round(alpha * 255.0F)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private float visibility() {
        long now = System.currentTimeMillis();
        if (closingAt >= 0) return 1.0F - ease((now - closingAt) / (float) CLOSE_MS);
        return ease((now - openedAt) / (float) OPEN_MS);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        float vis = visibility();
        long now = System.currentTimeMillis();
        scroll += (scrollTarget - scroll) * 0.25F;

        g.fill(0, 0, this.width, this.height, col(0x050308, 0.82F * vis));

        int pw = Math.min(this.width - 30, 400);
        int px = (this.width - pw) / 2;
        int slide = Math.round((1.0F - vis) * 26);
        int top = 46 + slide, bottom = this.height - 30 + slide;
        List<QuestView> list = QuestClient.quests();

        // title with a double rule
        float tAlpha = vis;
        String head = "КВЕСТИ";
        g.pose().pushMatrix();
        g.pose().translate(this.width / 2.0F, 12 + slide);
        g.pose().scale(2.0F, 2.0F);
        g.drawString(mc.font, head, -mc.font.width(head) / 2, 0, col(0xF2C24A, tAlpha));
        g.pose().popMatrix();
        int doneCount = 0;
        for (QuestView q : list) if (q.done()) doneCount++;
        String counter = "Пройдено: " + doneCount + " / " + list.size();
        g.drawString(mc.font, counter, (this.width - mc.font.width(counter)) / 2, 30 + slide, col(0xB8B0C0, tAlpha));
        int ruleW = Math.round(pw * vis);
        g.fill(this.width / 2 - ruleW / 2, 41 + slide, this.width / 2 + ruleW / 2, 42 + slide, col(0xF2C24A, 0.9F * vis));

        // panel
        g.fill(px - 2, top - 2, px + pw + 2, bottom + 2, col(0x3A3040, vis));
        g.fillGradient(px, top, px + pw, bottom, col(0x1A1420, 0.96F * vis), col(0x0E0A12, 0.96F * vis));

        g.enableScissor(px, top, px + pw, bottom);
        int y = top + 8 - Math.round(scroll);
        if (list.isEmpty()) {
            g.drawString(mc.font, "Квестів поки немає.", px + 14, y, col(0xAAAAAA, vis));
            y += 14;
        }
        int index = 0;
        for (QuestView q : list) {
            float reveal = closingAt >= 0 ? vis
                    : ease((now - openedAt - OPEN_MS / 2 - index * CARD_DELAY_MS) / (float) CARD_FADE_MS);
            index++;
            int cardTop = y + Math.round((1.0F - reveal) * 14);
            int inner = pw - 36;
            int accent = q.done() ? 0x55E070 : 0xF2C24A;

            // measure first, so the background can be drawn before the text
            int h = 8 + 12;
            List<net.minecraft.util.FormattedCharSequence> desc = mc.font.split(Component.literal(q.desc()), inner);
            h += desc.size() * 10 + (desc.isEmpty() ? 0 : 3);
            h += 10;   // progress bar
            int stepsTotal = q.steps().size(), stepsDone = 0;
            java.util.ArrayList<List<net.minecraft.util.FormattedCharSequence>> stepLines = new java.util.ArrayList<>();
            for (QuestView.Step s : q.steps()) {
                if (s.status() == 2) stepsDone++;
                List<net.minecraft.util.FormattedCharSequence> lines = mc.font.split(Component.literal(s.text()), inner - 18);
                stepLines.add(lines);
                h += Math.max(12, lines.size() * 10 + 2);
            }
            List<net.minecraft.util.FormattedCharSequence> reward = q.rewardText().isEmpty() ? List.of()
                    : mc.font.split(Component.literal("Нагорода: " + q.rewardText()), inner - 12);
            h += reward.isEmpty() ? 0 : reward.size() * 10 + 5;
            h += 6;

            float a = vis * reveal;
            g.fill(px + 8, cardTop, px + pw - 8, cardTop + h, col(q.done() ? 0x14261A : 0x201A28, 0.95F * a));
            g.fill(px + 8, cardTop, px + 11, cardTop + h, col(accent, a));
            g.fill(px + 8, cardTop, px + pw - 8, cardTop + 1, col(0xFFFFFF, 0.07F * a));

            int ty = cardTop + 6;
            g.drawString(mc.font, q.title(), px + 18, ty, col(accent, a));
            if (q.done()) {
                String tag = "ПРОЙДЕНО";
                g.drawString(mc.font, tag, px + pw - 16 - mc.font.width(tag), ty, col(0x55E070, a));
            }
            ty += 12;
            for (var seq : desc) {
                g.drawString(mc.font, seq, px + 18, ty, col(0xCFC8D4, a));
                ty += 10;
            }
            if (!desc.isEmpty()) ty += 3;

            // progress bar
            int barW = pw - 36;
            float frac = stepsTotal == 0 ? 0 : (q.done() ? 1.0F : stepsDone / (float) stepsTotal);
            g.fill(px + 18, ty, px + 18 + barW, ty + 4, col(0x000000, 0.55F * a));
            g.fill(px + 18, ty, px + 18 + Math.round(barW * frac), ty + 4, col(accent, a));
            ty += 10;

            int si = 0;
            for (QuestView.Step s : q.steps()) {
                int sc = s.status() == 2 ? 0x55E070 : s.status() == 1 ? 0xFFFFFF : 0x7E7688;
                int bx = px + 18, by = ty + 1;
                g.fill(bx, by, bx + 9, by + 9, col(sc, 0.9F * a));
                g.fill(bx + 1, by + 1, bx + 8, by + 8, col(0x15101A, a));
                if (s.status() == 2) {
                    g.fill(bx + 2, by + 4, bx + 4, by + 6, col(sc, a));
                    g.fill(bx + 3, by + 5, bx + 5, by + 7, col(sc, a));
                    g.fill(bx + 4, by + 3, bx + 7, by + 5, col(sc, a));
                } else if (s.status() == 1) {
                    float pulse = 0.55F + 0.45F * (float) Math.sin(now / 220.0);
                    g.fill(bx + 3, by + 3, bx + 6, by + 6, col(0xF2C24A, a * pulse));
                }
                List<net.minecraft.util.FormattedCharSequence> lines = stepLines.get(si++);
                int ly = ty;
                for (var seq : lines) {
                    g.drawString(mc.font, seq, px + 32, ly + 1, col(sc, a));
                    ly += 10;
                }
                ty += Math.max(12, lines.size() * 10 + 2);
            }
            if (!reward.isEmpty()) {
                ty += 3;
                int ry = ty;
                g.drawString(mc.font, "*", px + 18, ry, col(0xE6B93A, a));
                for (var seq : reward) {
                    g.drawString(mc.font, seq, px + 26, ry, col(0xE6B93A, a));
                    ry += 10;
                }
            }
            y += h + 8;
        }
        contentHeight = y + Math.round(scroll) - top;
        g.disableScissor();

        // scrollbar
        float viewH = bottom - top;
        if (contentHeight > viewH) {
            float frac = viewH / contentHeight;
            int barH = Math.max(18, Math.round(viewH * frac));
            float maxScroll = contentHeight - viewH;
            int barY = top + Math.round((viewH - barH) * (maxScroll <= 0 ? 0 : scroll / maxScroll));
            g.fill(px + pw - 5, top + 2, px + pw - 3, bottom - 2, col(0x000000, 0.4F * vis));
            g.fill(px + pw - 5, barY, px + pw - 3, barY + barH, col(0xF2C24A, 0.8F * vis));
        }

        String hint = "Колесо миші: прокрутка   Esc: закрити";
        g.drawString(mc.font, hint, (this.width - mc.font.width(hint)) / 2, this.height - 16 + slide, col(0x8A8294, vis));
    }
}

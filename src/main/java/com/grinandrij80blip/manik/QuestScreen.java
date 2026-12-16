package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The quest menu opened with J: one card per quest, scrollable. */
public final class QuestScreen extends Screen {
    private int scroll;
    private int contentHeight;

    public QuestScreen() {
        super(Component.literal("Квести"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int view = this.height - 70;
        scroll = (int) Math.max(0, Math.min(Math.max(0, contentHeight - view), scroll - scrollY * 14));
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(0, 0, this.width, this.height, 0xCC050308);
        int pw = Math.min(this.width - 30, 380);
        int px = (this.width - pw) / 2;
        String head = "КВЕСТИ";
        g.drawString(mc.font, head, (this.width - mc.font.width(head)) / 2, 14, 0xFFF2C24A);
        int top = 34, bottom = this.height - 28;
        g.fill(px - 2, top - 2, px + pw + 2, bottom + 2, 0xFF3A3040);
        g.fill(px, top, px + pw, bottom, 0xF0120E16);
        List<QuestView> list = QuestClient.quests();
        g.enableScissor(px, top, px + pw, bottom);
        int y = top + 6 - scroll;
        if (list.isEmpty()) {
            g.drawString(mc.font, "Квестів поки немає.", px + 10, y, 0xFFAAAAAA);
            y += 12;
        }
        for (QuestView q : list) {
            int cardTop = y;
            int accent = q.done() ? 0xFF55E070 : 0xFFF2C24A;
            int inner = pw - 24;
            int ty = y + 6;
            g.drawString(mc.font, (q.done() ? "[ПРОЙДЕНО] " : "") + q.title(), px + 12, ty, accent);
            ty += 12;
            for (var seq : mc.font.split(Component.literal(q.desc()), inner)) {
                g.drawString(mc.font, seq, px + 12, ty, 0xFFD8D0D0);
                ty += 10;
            }
            ty += 3;
            for (QuestView.Step s : q.steps()) {
                int col = s.status() == 2 ? 0xFF55E070 : s.status() == 1 ? 0xFFFFFFFF : 0xFF807888;
                String mark = s.status() == 2 ? "[x] " : s.status() == 1 ? "[>] " : "[ ] ";
                for (var seq : mc.font.split(Component.literal(mark + s.text()), inner - 4)) {
                    g.drawString(mc.font, seq, px + 16, ty, col);
                    ty += 10;
                }
            }
            if (!q.rewardText().isEmpty()) {
                ty += 3;
                for (var seq : mc.font.split(Component.literal("Нагорода: " + q.rewardText()), inner)) {
                    g.drawString(mc.font, seq, px + 12, ty, 0xFFE6B93A);
                    ty += 10;
                }
            }
            ty += 6;
            g.fill(px + 6, cardTop, px + 8, ty - 3, accent);
            g.fill(px + 6, ty - 1, px + pw - 6, ty, 0x55FFFFFF);
            y = ty + 6;
        }
        contentHeight = y + scroll - top;
        g.disableScissor();
        String hint = "Колесо миші: прокрутка · Esc: закрити";
        g.drawString(mc.font, hint, (this.width - mc.font.width(hint)) / 2, this.height - 18, 0xFF8A8294);
    }
}

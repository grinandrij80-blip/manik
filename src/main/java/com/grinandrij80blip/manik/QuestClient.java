package com.grinandrij80blip.manik;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayList;
import java.util.List;

/** Client side of quests: the shared list, the J key and the animated banner for new and finished quests. */
public final class QuestClient {
    public static KeyMapping KEY;
    private static List<QuestView> quests = new ArrayList<>();

    private static final long SLIDE_MS = 450, HOLD_MS = 3600;
    private static final List<Object[]> QUEUE = new ArrayList<>();
    private static long shownAt;
    private static int kind;
    private static String title = "";
    private static boolean showing;

    public static void register() {
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            KEY = new KeyMapping("key.manik.quests", InputConstants.Type.KEYSYM,
                    InputConstants.KEY_J, KeyMapping.Category.MISC);
            event.register(KEY);
        });
        AddGuiOverlayLayersEvent.BUS.addListener(event ->
                event.getLayeredDraw().add(Identifier.parse("manik:quest_banner"), QuestClient::render));
        TickEvent.ClientTickEvent.Post.BUS.addListener(QuestClient::onTick);
    }

    public static List<QuestView> quests() {
        return quests;
    }

    public static void setQuests(List<QuestView> list) {
        quests = list;
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || mc.screen instanceof QuestScreen) mc.setScreen(new QuestScreen());
    }

    public static void toast(int k, String t) {
        QUEUE.add(new Object[]{k, t});
    }

    private static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (KEY == null) return;
        while (KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null) ManikNetwork.sendQuestOpenRequest();
        }
        if (!showing && !QUEUE.isEmpty() && mc.player != null) {
            Object[] next = QUEUE.remove(0);
            kind = (Integer) next[0];
            title = (String) next[1];
            shownAt = System.currentTimeMillis();
            showing = true;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    kind == 1 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
        }
    }

    private static float ease(float x) {
        x = Math.max(0.0F, Math.min(1.0F, x));
        return x * x * (3.0F - 2.0F * x);
    }

    private static void render(GuiGraphics g, net.minecraft.client.DeltaTracker deltaTracker) {
        if (!showing) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) { showing = false; return; }
        long t = System.currentTimeMillis() - shownAt;
        long total = SLIDE_MS * 2 + HOLD_MS;
        if (t > total) { showing = false; return; }
        float in = ease(t / (float) SLIDE_MS);
        float out = ease((total - t) / (float) SLIDE_MS);
        float vis = Math.min(in, out);
        boolean done = kind == 1;
        String head = done ? "КВЕСТ ПРОЙДЕНО" : "НОВИЙ КВЕСТ";
        int accent = done ? 0x55E070 : 0xF2C24A;
        int w = Math.max(190, Math.max(mc.font.width(title), mc.font.width(head)) + 44);
        int h = 36;
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = Math.round(-h + (h + 22) * vis);
        int a = Math.round(235 * vis);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, (a << 24) | accent);
        g.fill(x, y, x + w, y + h, (a << 24) | 0x14101A);
        g.fill(x, y + h - 3, x + Math.round(w * Math.min(1.0F, t / (float) total)), y + h, (a << 24) | accent);
        // little icon: a scroll for new quests, a check mark for finished ones
        int ix = x + 9, iy = y + 9;
        int ic = (a << 24) | accent;
        if (done) {
            g.fill(ix, iy + 9, ix + 3, iy + 12, ic);
            g.fill(ix + 3, iy + 12, ix + 6, iy + 15, ic);
            g.fill(ix + 6, iy + 9, ix + 9, iy + 12, ic);
            g.fill(ix + 9, iy + 6, ix + 12, iy + 9, ic);
            g.fill(ix + 12, iy + 3, ix + 15, iy + 6, ic);
        } else {
            g.fill(ix + 3, iy, ix + 13, iy + 3, ic);
            g.fill(ix + 5, iy + 4, ix + 11, iy + 14, ic);
            g.fill(ix + 3, iy + 14, ix + 13, iy + 17, ic);
            g.fill(ix + 7, iy + 6, ix + 9, iy + 8, (a << 24) | 0x14101A);
        }
        g.drawString(mc.font, head, x + 30, y + 7, (Math.max(8, a) << 24) | accent);
        g.drawString(mc.font, title, x + 30, y + 19, (Math.max(8, a) << 24) | 0xF4F0E8);
    }

    private QuestClient() {}
}

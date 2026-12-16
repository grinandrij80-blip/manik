package com.grinandrij80blip.manik;

import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/** What a quest looks like for the player: sent from the server, drawn by the client. */
public record QuestView(String id, String title, String desc, String rewardText, boolean done, List<Step> steps) {
    /** status: 0 = later, 1 = current, 2 = done. */
    public record Step(String text, int status) {}

    public static void writeAll(RegistryFriendlyByteBuf buf, List<QuestView> list) {
        buf.writeVarInt(list.size());
        for (QuestView q : list) {
            buf.writeUtf(q.id(), 64);
            buf.writeUtf(q.title(), 256);
            buf.writeUtf(q.desc(), 1024);
            buf.writeUtf(q.rewardText(), 512);
            buf.writeBoolean(q.done());
            buf.writeVarInt(q.steps().size());
            for (Step s : q.steps()) {
                buf.writeUtf(s.text(), 512);
                buf.writeVarInt(s.status());
            }
        }
    }

    public static List<QuestView> readAll(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<QuestView> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String id = buf.readUtf(64), title = buf.readUtf(256), desc = buf.readUtf(1024), reward = buf.readUtf(512);
            boolean done = buf.readBoolean();
            int m = buf.readVarInt();
            List<Step> steps = new ArrayList<>();
            for (int k = 0; k < m; k++) steps.add(new Step(buf.readUtf(512), buf.readVarInt()));
            list.add(new QuestView(id, title, desc, reward, done, steps));
        }
        return list;
    }
}

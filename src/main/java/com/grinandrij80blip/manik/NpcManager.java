package com.grinandrij80blip.manik;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * NPCs you can talk to. Each one is a vanilla mannequin (skin by nickname) that cannot be hurt,
 * with a name, lines of dialogue and a pose (stand, sit, lie). Only the admin, and only in creative
 * mode, can create or change them. The only ways to remove one are /npc kill and /kill.
 */
public final class NpcManager {
    private static final String TAG = "manik_npc";
    private static final String ID_PREFIX = "manik_npc_id_";
    private static final String SEAT_PREFIX = "manik_npc_seat_";
    private static final String FILE = "manik_npcs.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    static final class Npc {
        String name = "";
        String skin = "";
        String pose = "stand";
        double sitHeight = 0.45;
        List<String> lines = new ArrayList<>();
    }

    private static final Map<String, Npc> NPCS = new LinkedHashMap<>();
    private static MinecraftServer server;

    private static final class Task {
        int left;
        final Runnable action;
        Task(int left, Runnable action) { this.left = left; this.action = action; }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<UUID, Long> TALKING_UNTIL = new HashMap<>();

    // ---------------------------------------------------------------- storage

    public static void load(MinecraftServer s) {
        server = s;
        NPCS.clear();
        TASKS.clear();
        try {
            Path path = s.getWorldPath(LevelResource.ROOT).resolve(FILE);
            if (Files.exists(path)) {
                Map<String, Npc> map = GSON.fromJson(Files.readString(path), new TypeToken<LinkedHashMap<String, Npc>>() {}.getType());
                if (map != null) NPCS.putAll(map);
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        if (server == null) return;
        try {
            Files.writeString(server.getWorldPath(LevelResource.ROOT).resolve(FILE), GSON.toJson(NPCS));
        } catch (Exception ignored) {
        }
    }

    public static boolean exists(String id) { return NPCS.containsKey(id); }

    public static List<String> ids() { return new ArrayList<>(NPCS.keySet()); }

    public static String displayName(String id) {
        Npc n = NPCS.get(id);
        return n == null || n.name.isEmpty() ? id : n.name;
    }

    // ---------------------------------------------------------------- finding entities

    private static Entity findTagged(String tag) {
        if (server == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) if (e.getTags().contains(tag)) return e;
        }
        return null;
    }

    private static Entity find(String id) { return findTagged(ID_PREFIX + id); }

    private static String idOf(Entity e) {
        for (String t : e.getTags()) if (t.startsWith(ID_PREFIX)) return t.substring(ID_PREFIX.length());
        return null;
    }

    private static void run(ServerLevel level, Vec3 pos, String command) {
        CommandSourceStack src = server.createCommandSourceStack().withLevel(level).withPosition(pos).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(src, command);
    }

    private static String cleanText(String text) {
        return text.replace("\"", "").replace("\\", "").trim();
    }

    private static boolean validNick(String nick) { return nick.matches("[A-Za-z0-9_]{1,16}"); }

    // ---------------------------------------------------------------- dialogue

    public static boolean onAttack(AttackEntityEvent event) {
        return event.getTarget().getTags().contains(TAG);
    }

    /** Right click: the NPC talks. Cancelled on the server only (tags are not known to the client). */
    public static boolean onInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (!target.getTags().contains(TAG) || !(event.getEntity() instanceof ServerPlayer player)) return false;
        if (event.getHand() != InteractionHand.MAIN_HAND) return true;
        String id = idOf(target);
        if (id == null) return true;
        Npc npc = NPCS.get(id);
        if (npc != null && player.isCreative() && QuestAdmin.canUse(player.createCommandSourceStack())) {
            ManikNetwork.sendNpcEdit(player, id, npc.name, npc.skin, npc.pose, (float) npc.sitHeight,
                    String.join(" | ", npc.lines));
            return true;
        }
        talk(player, id, target);
        return true;
    }

    private static void talk(ServerPlayer player, String id, Entity npcEntity) {
        Npc npc = NPCS.get(id);
        if (npc == null) return;
        long now = player.level().getGameTime();
        Long until = TALKING_UNTIL.get(player.getUUID());
        if (until != null && now < until) return;
        List<String> lines = npc.lines.isEmpty() ? List.of("...") : npc.lines;
        TALKING_UNTIL.put(player.getUUID(), now + 35L * lines.size() + 10);
        String name = npc.name.isEmpty() ? id : npc.name;
        for (int i = 0; i < lines.size(); i++) {
            final String line = lines.get(i);
            Runnable send = () -> {
                player.sendSystemMessage(Component.literal("[" + name + "] ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
                bubble(npcEntity, id, line, 34);
                if (npcEntity.level() instanceof ServerLevel level) {
                    level.playSound(null, npcEntity.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1.0F);
                }
            };
            if (i == 0) send.run(); else TASKS.add(new Task(i * 35, send));
        }
        QuestManager.talk(player, id);
    }

    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        server = event.server();
        if (server.getTickCount() % 100 == 0) sweepBubbles();
        if (TASKS.isEmpty()) return;
        List<Task> ready = new ArrayList<>();
        for (Task t : TASKS) if (--t.left <= 0) ready.add(t);
        TASKS.removeAll(ready);
        for (Task t : ready) {
            try { t.action.run(); } catch (Exception ignored) {}
        }
    }

    // ---------------------------------------------------------------- edit menu

    public static void onEditSave(ServerPlayer player, String id, String name, String skin, String pose, float height, String lines) {
        if (!player.isCreative() || !QuestAdmin.canUse(player.createCommandSourceStack())) return;
        Npc n = NPCS.get(id);
        Entity e = find(id);
        if (n == null || e == null || !(e.level() instanceof ServerLevel level)) {
            player.sendSystemMessage(Component.literal("NPC зараз не завантажений."));
            return;
        }
        skin = skin.trim();
        if (!skin.isEmpty() && !validNick(skin)) {
            player.sendSystemMessage(Component.literal("Нік: до 16 символів, літери, цифри й _."));
            skin = n.skin;
        }
        n.name = cleanText(name);
        e.setCustomName(Component.literal(n.name.isEmpty() ? id : n.name));
        e.setCustomNameVisible(true);
        if (!skin.equals(n.skin) && !skin.isEmpty()) {
            run(level, e.position(), "data merge entity " + e.getUUID() + " {profile:\"" + skin + "\"}");
        }
        n.skin = skin;
        n.lines = new ArrayList<>();
        for (String part : lines.split("\\|")) if (!part.trim().isEmpty()) n.lines.add(part.trim());
        if (!List.of("stand", "sit", "lie").contains(pose)) pose = "stand";
        boolean poseChanged = !pose.equals(n.pose) || (pose.equals("sit") && Math.abs(height - n.sitHeight) > 0.001);
        n.pose = pose;
        if (height >= 0 && height <= 2) n.sitHeight = height;
        save();
        if (poseChanged) applyPose(id);
        player.sendSystemMessage(Component.literal("NPC збережено."));
    }

    // ---------------------------------------------------------------- speech bubble

    private static final String BUBBLE = "manik_npc_bubble";

    private static void bubble(Entity npcEntity, String id, String line, int ticks) {
        if (!(npcEntity.level() instanceof ServerLevel level)) return;
        for (Entity old : allOf(level)) {
            if (old.getTags().contains(BUBBLE + "_" + id)) old.discard();
        }
        String text = line.replace("\\", "").replace("\"", "'");
        double up = "stand".equals(NPCS.containsKey(id) ? NPCS.get(id).pose : "stand") ? 2.55 : 1.9;
        Vec3 p = npcEntity.position();
        run(level, p, String.format(Locale.ROOT,
                "summon minecraft:text_display %.3f %.3f %.3f {text:{text:\"%s\",color:\"black\"},billboard:\"center\","
                        + "background:-855638017,line_width:150,see_through:0b,Tags:[\"%s\",\"%s_%s\"]}",
                p.x, p.y + up, p.z, text, BUBBLE, BUBBLE, id));
        TASKS.add(new Task(ticks, () -> {
            for (Entity old : allOf(level)) {
                if (old.getTags().contains(BUBBLE + "_" + id) && old.tickCount >= ticks - 2) old.discard();
            }
        }));
    }

    private static List<Entity> allOf(ServerLevel level) {
        List<Entity> list = new ArrayList<>();
        for (Entity e : level.getAllEntities()) list.add(e);
        return list;
    }

    private static void sweepBubbles() {
        if (server == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : allOf(level)) {
                if (e.getTags().contains(BUBBLE) && e.tickCount > 400) e.discard();
            }
        }
    }

    // ---------------------------------------------------------------- pose

    private static void discardSeat(String id) {
        Entity seat = findTagged(SEAT_PREFIX + id);
        Entity npc = find(id);
        if (npc != null) npc.stopRiding();
        if (seat != null) seat.discard();
    }

    private static void applyPose(String id) {
        Npc data = NPCS.get(id);
        Entity npc = find(id);
        if (data == null || npc == null || !(npc.level() instanceof ServerLevel level)) return;
        discardSeat(id);
        String uuid = npc.getUUID().toString();
        Vec3 pos = npc.position();
        switch (data.pose) {
            case "lie" -> run(level, pos, "data merge entity " + uuid + " {pose:\"sleeping\",immovable:1b}");
            case "sit" -> {
                run(level, pos, "data merge entity " + uuid + " {pose:\"standing\",immovable:0b}");
                final double baseY = pos.y;
                final double wantedFeetY = baseY + data.sitHeight - 0.75;
                run(level, pos, String.format(Locale.ROOT,
                        "summon minecraft:armor_stand %.3f %.3f %.3f {Invisible:1b,Marker:1b,NoGravity:1b,Silent:1b,"
                                + "Invulnerable:1b,Tags:[\"%s\",\"%s%s\"]}",
                        pos.x, pos.y, pos.z, TAG + "_seat", SEAT_PREFIX, id));
                Entity seat = findTagged(SEAT_PREFIX + id);
                if (seat != null) {
                    run(level, pos, "ride " + uuid + " mount " + seat.getUUID());
                    // The rider's height over the seat is calibrated a moment later, so the NPC sits at the wanted height.
                    TASKS.add(new Task(4, () -> {
                        Entity n = find(id), s = findTagged(SEAT_PREFIX + id);
                        if (n != null && s != null) s.setPos(s.getX(), s.getY() + (wantedFeetY - n.getY()), s.getZ());
                    }));
                }
            }
            default -> run(level, pos, "data merge entity " + uuid + " {pose:\"standing\",immovable:1b}");
        }
    }

    // ---------------------------------------------------------------- commands

    private static boolean denied(CommandSourceStack src) {
        if (src.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            src.sendFailure(Component.literal("NPC можна змінювати лише в творчому режимі."));
            return true;
        }
        return false;
    }

    private static com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> idHints() {
        return (c, b) -> SharedSuggestionProvider.suggest(NPCS.keySet(), b);
    }

    private static Npc need(CommandSourceStack src, String id) {
        Npc n = NPCS.get(id);
        if (n == null) src.sendFailure(Component.literal("NPC «" + id + "» немає. /npc list"));
        return n;
    }

    private static void ok(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("npc")
                .requires(QuestAdmin::canUse)
                .executes(ctx -> {
                    ok(ctx.getSource(), "/npc spawn|skin|name|say|pose|here|kill|list. Змінювати можна лише в творчому режимі.");
                    return 1;
                })
                .then(Commands.literal("spawn").then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "id"), ""))
                        .then(Commands.argument("skin", StringArgumentType.word())
                                .executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "id"),
                                        StringArgumentType.getString(ctx, "skin"))))))
                .then(Commands.literal("skin").then(Commands.argument("id", StringArgumentType.word()).suggests(idHints())
                        .then(Commands.argument("nick", StringArgumentType.word()).executes(ctx -> {
                            if (denied(ctx.getSource())) return 0;
                            String id = StringArgumentType.getString(ctx, "id"), nick = StringArgumentType.getString(ctx, "nick");
                            Npc n = need(ctx.getSource(), id);
                            if (n == null) return 0;
                            if (!validNick(nick)) {
                                ctx.getSource().sendFailure(Component.literal("Нік: до 16 символів, літери, цифри й _."));
                                return 0;
                            }
                            Entity e = find(id);
                            if (e == null || !(e.level() instanceof ServerLevel level)) {
                                ctx.getSource().sendFailure(Component.literal("NPC зараз не завантажений (підійди ближче)."));
                                return 0;
                            }
                            n.skin = nick;
                            save();
                            run(level, e.position(), "data merge entity " + e.getUUID() + " {profile:\"" + nick + "\"}");
                            ok(ctx.getSource(), "Скін NPC змінено на " + nick + ".");
                            return 1;
                        }))))
                .then(Commands.literal("name").then(Commands.argument("id", StringArgumentType.word()).suggests(idHints())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                            if (denied(ctx.getSource())) return 0;
                            String id = StringArgumentType.getString(ctx, "id");
                            Npc n = need(ctx.getSource(), id);
                            if (n == null) return 0;
                            n.name = cleanText(StringArgumentType.getString(ctx, "text"));
                            save();
                            Entity e = find(id);
                            if (e != null) {
                                e.setCustomName(Component.literal(n.name.isEmpty() ? id : n.name));
                                e.setCustomNameVisible(true);
                            }
                            ok(ctx.getSource(), "Ім'я NPC змінено.");
                            return 1;
                        }))))
                .then(Commands.literal("say").then(Commands.argument("id", StringArgumentType.word()).suggests(idHints())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                            if (denied(ctx.getSource())) return 0;
                            Npc n = need(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (n == null) return 0;
                            n.lines = new ArrayList<>();
                            for (String part : StringArgumentType.getString(ctx, "text").split("\\|")) {
                                if (!part.trim().isEmpty()) n.lines.add(part.trim());
                            }
                            save();
                            ok(ctx.getSource(), "Фраз у NPC: " + n.lines.size() + " (кілька фраз розділяй знаком |).");
                            return 1;
                        }))))
                .then(Commands.literal("pose").then(Commands.argument("id", StringArgumentType.word()).suggests(idHints())
                        .then(Commands.argument("pose", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("stand", "sit", "lie"), b))
                                .executes(ctx -> setPose(ctx.getSource(), StringArgumentType.getString(ctx, "id"),
                                        StringArgumentType.getString(ctx, "pose"), -1))
                                .then(Commands.argument("height", DoubleArgumentType.doubleArg(0.0, 2.0))
                                        .executes(ctx -> setPose(ctx.getSource(), StringArgumentType.getString(ctx, "id"),
                                                StringArgumentType.getString(ctx, "pose"),
                                                DoubleArgumentType.getDouble(ctx, "height")))))))
                .then(Commands.literal("here").then(Commands.argument("id", StringArgumentType.word()).suggests(idHints())
                        .executes(ctx -> {
                            if (denied(ctx.getSource())) return 0;
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String id = StringArgumentType.getString(ctx, "id");
                            if (need(ctx.getSource(), id) == null) return 0;
                            Entity e = find(id);
                            if (e == null) {
                                ctx.getSource().sendFailure(Component.literal("NPC зараз не завантажений."));
                                return 0;
                            }
                            discardSeat(id);
                            e.teleportTo((ServerLevel) p.level(), p.getX(), p.getY(), p.getZ(), Set.of(),
                                    p.getYRot() + 180.0F, 0.0F, true);
                            TASKS.add(new Task(2, () -> applyPose(id)));
                            ok(ctx.getSource(), "NPC переміщено до тебе.");
                            return 1;
                        })))
                .then(Commands.literal("kill").then(Commands.argument("id", StringArgumentType.word()).suggests(idHints())
                        .executes(ctx -> {
                            if (denied(ctx.getSource())) return 0;
                            String id = StringArgumentType.getString(ctx, "id");
                            if (need(ctx.getSource(), id) == null) return 0;
                            Entity e = find(id);
                            discardSeat(id);
                            if (e != null) e.discard();
                            NPCS.remove(id);
                            save();
                            ok(ctx.getSource(), "NPC видалено.");
                            return 1;
                        })))
                .then(Commands.literal("list").executes(ctx -> {
                    if (NPCS.isEmpty()) ok(ctx.getSource(), "NPC немає.");
                    for (Map.Entry<String, Npc> en : NPCS.entrySet()) {
                        Npc n = en.getValue();
                        ok(ctx.getSource(), en.getKey() + ": " + (n.name.isEmpty() ? en.getKey() : n.name)
                                + ", скін " + (n.skin.isEmpty() ? "стандартний" : n.skin) + ", поза " + n.pose
                                + ", фраз " + n.lines.size() + (find(en.getKey()) == null ? " [не завантажений]" : ""));
                    }
                    return 1;
                }));
    }

    private static int spawn(CommandSourceStack src, String id, String skin) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (denied(src)) return 0;
        ServerPlayer p = src.getPlayerOrException();
        if (NPCS.containsKey(id)) {
            src.sendFailure(Component.literal("NPC з таким id уже є."));
            return 0;
        }
        if (!skin.isEmpty() && !validNick(skin)) {
            src.sendFailure(Component.literal("Нік: до 16 символів, літери, цифри й _."));
            return 0;
        }
        Npc n = new Npc();
        n.name = id;
        n.skin = skin;
        n.lines.add("Привіт!");
        NPCS.put(id, n);
        save();
        ServerLevel level = (ServerLevel) p.level();
        String profile = skin.isEmpty() ? "" : ",profile:\"" + skin + "\"";
        run(level, p.position(), String.format(Locale.ROOT,
                "summon minecraft:mannequin %.3f %.3f %.3f {Rotation:[%.1ff,0f],Invulnerable:1b,immovable:1b,hide_description:1b,"
                        + "CustomName:\"%s\",CustomNameVisible:1b,Tags:[\"%s\",\"%s%s\"]%s}",
                p.getX(), p.getY(), p.getZ(), p.getYRot() + 180.0F, cleanText(id), TAG, ID_PREFIX, id, profile));
        if (find(id) == null) {
            NPCS.remove(id);
            save();
            src.sendFailure(Component.literal("Не вдалося створити NPC (манекен недоступний у цій версії?)."));
            return 0;
        }
        ok(src, "NPC створено. Змінюй: /npc skin, name, say, pose " + id);
        return 1;
    }

    private static int setPose(CommandSourceStack src, String id, String pose, double height) {
        if (denied(src)) return 0;
        Npc n = need(src, id);
        if (n == null) return 0;
        if (!List.of("stand", "sit", "lie").contains(pose)) {
            src.sendFailure(Component.literal("Поза: stand, sit або lie."));
            return 0;
        }
        if (find(id) == null) {
            src.sendFailure(Component.literal("NPC зараз не завантажений (підійди ближче)."));
            return 0;
        }
        n.pose = pose;
        if (height >= 0) n.sitHeight = height;
        save();
        applyPose(id);
        ok(src, "Поза NPC: " + pose + (pose.equals("sit") ? " (висота сидіння " + n.sitHeight + " блока)" : "") + ".");
        return 1;
    }

    private NpcManager() {}
}

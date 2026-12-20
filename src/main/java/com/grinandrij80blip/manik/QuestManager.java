package com.grinandrij80blip.manik;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Quests made from commands. Every quest is a list of steps, each step is one "brick"
 * (click a frame, collect items, fix generators, ...). Progress is shared by all survivors,
 * resets every round for unfinished quests, and finished quests stay finished for good.
 */
public final class QuestManager {
    public static final String MARK_KEY = "manik_mark";
    private static final String CROSS_TAG = "manik_cross";
    private static final String FILE = "manik_quests.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final List<String> TYPES = List.of("click_frame", "click_block", "collect", "generator",
            "lever", "rockets", "stun", "escape", "survive", "reach", "take_frame", "deliver", "talk", "stay");

    public static final class Step {
        String type = "";
        String target = "";
        String text = "";
        String prize = "";
        String prizeText = "";
        int count = 1;
        transient int progress;
        transient final Set<String> seen = new HashSet<>();
    }

    public static final class Quest {
        String id = "";
        String title = "";
        String desc = "";
        String rewardText = "";
        String reward = "";
        boolean done;
        List<Step> steps = new ArrayList<>();
        transient int cur;
    }

    private static final Map<String, Quest> QUESTS = new LinkedHashMap<>();
    private static MinecraftServer server;
    private static int startTicks;
    private static boolean cleaned;

    // ---------------------------------------------------------------- storage

    public static void load(MinecraftServer s) {
        server = s;
        QUESTS.clear();
        cleaned = false;
        startTicks = 0;
        try {
            Path path = s.getWorldPath(LevelResource.ROOT).resolve(FILE);
            if (Files.exists(path)) {
                List<Quest> list = GSON.fromJson(Files.readString(path), new TypeToken<List<Quest>>() {}.getType());
                if (list != null) for (Quest q : list) {
                    if (q == null || q.id == null || q.id.isEmpty()) continue;
                    if (q.steps == null) q.steps = new ArrayList<>();
                    QUESTS.put(q.id, q);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        if (server == null) return;
        try {
            Files.writeString(server.getWorldPath(LevelResource.ROOT).resolve(FILE),
                    GSON.toJson(new ArrayList<>(QUESTS.values())));
        } catch (Exception ignored) {
        }
    }

    // ---------------------------------------------------------------- item marks

    public static String markOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return "";
        return data.copyTag().getStringOr(MARK_KEY, "");
    }

    private static boolean itemMatches(String spec, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (spec.startsWith("#")) return spec.substring(1).equals(markOf(stack));
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(spec);
    }

    // ---------------------------------------------------------------- progress

    private static boolean isActive(ServerPlayer p) {
        return GameConfig.isRunning() && p.isAlive() && p.getTags().contains("manik_survivor");
    }

    private static List<ServerPlayer> survivors() {
        List<ServerPlayer> list = new ArrayList<>();
        if (server == null) return list;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (isActive(p)) list.add(p);
        return list;
    }

    /** A survivor talked to an NPC. Each player counts once per step. */
    public static void talk(ServerPlayer player, String npcId) {
        if (!isActive(player)) return;
        advance("talk", player, player.getUUID().toString(), npcId);
    }

    /** A plain event of the game: "generator", "lever", "rockets", "stun", "escape". */
    public static void event(String type, ServerPlayer player) {
        if (player == null || !isActive(player)) return;
        advance(type, player, null, null);
    }

    /** Adds one to every quest whose current step has this type and passes the filter. */
    private static boolean advance(String type, ServerPlayer player, String key, String target) {
        boolean any = false;
        for (Quest q : new ArrayList<>(QUESTS.values())) {
            if (q.done || q.steps.isEmpty() || q.cur >= q.steps.size()) continue;
            Step s = q.steps.get(q.cur);
            if (!s.type.equals(type)) continue;
            if (target != null && !target.equals(s.target)) continue;
            if (key != null && !s.seen.add(key)) continue;
            s.progress++;
            any = true;
            if (s.progress >= s.count) finishStep(q, player);
        }
        if (any) syncAll();
        return any;
    }

    private static void runReward(String command, ServerPlayer player, String questId) {
        if (command == null || command.isBlank() || server == null) return;
        String name = player != null ? player.getName().getString() : "";
        String cmd = command.replace("@w", name);
        try {
            CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput();
            if (player != null && player.level() instanceof ServerLevel lvl) {
                src = src.withLevel(lvl).withPosition(player.position());
            }
            server.getCommands().performPrefixedCommand(src, cmd);
        } catch (Exception e) {
            server.getPlayerList().broadcastSystemMessage(
                    Component.literal("MANIK: помилка в команді нагороди квесту " + questId), false);
        }
    }

    private static void finishStep(Quest q, ServerPlayer player) {
        runReward(q.steps.get(q.cur).prize, player, q.id);
        q.cur++;
        if (q.cur >= q.steps.size()) complete(q, player);
    }

    private static void complete(Quest q, ServerPlayer player) {
        q.done = true;
        save();
        if (server == null) return;
        server.getPlayerList().broadcastSystemMessage(Component.literal("MANIK: квест пройдено: " + q.title), false);
        for (ServerPlayer p : survivors()) ManikNetwork.sendQuestToast(p, 1, q.title);
        runReward(q.reward, player, q.id);
    }

    // ---------------------------------------------------------------- clicks

    /** Right click on a frame (called from the frame guard). Counts once per frame. */
    public static void onFrameClick(ServerPlayer player, ItemFrame frame) {
        if (!isActive(player) || !(frame.level() instanceof ServerLevel level)) return;
        ItemStack stack = frame.getItem();
        if (stack.isEmpty()) return;
        String key = frame.getUUID().toString();
        boolean counted = false;
        for (Quest q : new ArrayList<>(QUESTS.values())) {
            if (q.done || q.steps.isEmpty() || q.cur >= q.steps.size()) continue;
            Step s = q.steps.get(q.cur);
            if (!s.type.equals("click_frame") || !itemMatches(s.target, stack)) continue;
            if (!s.seen.add(key)) continue;
            s.progress++;
            counted = true;
            if (s.progress >= s.count) finishStep(q, player);
        }
        if (counted) {
            spawnCross(level, frame);
            level.playSound(null, frame.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.3F);
            syncAll();
        }
    }

    /**
     * A survivor hits a frame while a "take from frame" step wants its item. The frame keeps its item,
     * the player gets an exact copy, so the quest can be repeated every round. Returns true to cancel the hit.
     */
    public static boolean onFrameTake(ServerPlayer player, ItemFrame frame) {
        if (!isActive(player) || !(frame.level() instanceof ServerLevel level)) return false;
        ItemStack stack = frame.getItem();
        if (stack.isEmpty()) return false;
        String key = frame.getUUID().toString();
        boolean matched = false, counted = false;
        for (Quest q : new ArrayList<>(QUESTS.values())) {
            if (q.done || q.steps.isEmpty() || q.cur >= q.steps.size()) continue;
            Step s = q.steps.get(q.cur);
            if (!s.type.equals("take_frame") || !itemMatches(s.target, stack)) continue;
            matched = true;
            if (!s.seen.add(key)) continue;
            s.progress++;
            counted = true;
            if (s.progress >= s.count) finishStep(q, player);
        }
        if (counted) {
            ItemStack copy = stack.copy();
            if (!player.getInventory().add(copy)) player.drop(copy, false);
            spawnCross(level, frame);
            level.playSound(null, frame.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.8F, 1.3F);
            syncAll();
        } else if (matched) {
            player.displayClientMessage(Component.literal("З цієї рамки ти вже брав предмет."), true);
        }
        return matched;
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isActive(player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String key = level.dimension() + "@" + pos.asLong();
        if (advance("click_block", player, key, id)) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    10, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
    }

    private static void spawnCross(ServerLevel level, ItemFrame frame) {
        Direction d = frame.getDirection();
        Vec3 p = frame.position().add(d.getStepX() * 0.07, d.getStepY() * 0.07, d.getStepZ() * 0.07);
        String cmd = String.format(Locale.ROOT,
                "summon minecraft:item_display %.3f %.3f %.3f {Tags:[\"%s\"],Rotation:[%.1ff,%.1ff],"
                        + "item:{id:\"manik:quest_cross\",count:1},item_display:\"fixed\","
                        + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                        + "translation:[0f,0f,0f],scale:[0.55f,0.55f,0.55f]}}",
                p.x, p.y, p.z, CROSS_TAG, frame.getYRot(), frame.getXRot());
        try {
            server.getCommands().performPrefixedCommand(
                    server.createCommandSourceStack().withLevel(level).withSuppressedOutput(), cmd);
        } catch (Exception ignored) {
        }
    }

    private static void clearCrosses() {
        if (server == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> list = new ArrayList<>();
            for (Entity e : level.getAllEntities()) if (e.getTags().contains(CROSS_TAG)) list.add(e);
            for (Entity e : list) e.discard();
        }
    }

    // ---------------------------------------------------------------- ticking steps

    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer s = event.server();
        server = s;
        if (!cleaned && ++startTicks > 60) {
            cleaned = true;
            clearCrosses();
        }
        if (QUESTS.isEmpty() || !GameConfig.isRunning() || s.getTickCount() % 20 != 0) return;
        List<ServerPlayer> sv = survivors();
        if (sv.isEmpty()) return;
        boolean changed = false;
        for (Quest q : new ArrayList<>(QUESTS.values())) {
            if (q.done || q.steps.isEmpty() || q.cur >= q.steps.size()) continue;
            Step st = q.steps.get(q.cur);
            switch (st.type) {
                case "collect" -> {
                    int total = 0, bestCount = -1;
                    ServerPlayer best = sv.get(0);
                    for (ServerPlayer p : sv) {
                        int mine = 0;
                        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                            ItemStack stack = p.getInventory().getItem(i);
                            if (itemMatches(st.target, stack)) mine += stack.getCount();
                        }
                        total += mine;
                        if (mine > bestCount) { bestCount = mine; best = p; }
                    }
                    int value = Math.min(total, st.count);
                    if (value != st.progress) { st.progress = value; changed = true; }
                    if (total >= st.count) finishStep(q, best);
                }
                case "deliver" -> {
                    String[] a = st.target.split(" ");
                    try {
                        double x = Double.parseDouble(a[1]), y = Double.parseDouble(a[2]), z = Double.parseDouble(a[3]);
                        double r = Double.parseDouble(a[4]);
                        for (ServerPlayer p : sv) {
                            if (st.progress >= st.count) break;
                            if (p.distanceToSqr(x, y, z) > r * r) continue;
                            int given = 0;
                            for (int i = 0; i < p.getInventory().getContainerSize() && st.progress + given < st.count; i++) {
                                ItemStack stack = p.getInventory().getItem(i);
                                if (!itemMatches(a[0], stack)) continue;
                                int take = Math.min(stack.getCount(), st.count - st.progress - given);
                                stack.shrink(take);
                                given += take;
                            }
                            if (given > 0) {
                                st.progress += given;
                                changed = true;
                                p.displayClientMessage(Component.literal("Здано предметів: " + given), true);
                                if (st.progress >= st.count) finishStep(q, p);
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
                case "survive" -> {
                    st.progress++;
                    changed = true;
                    if (st.progress >= st.count) finishStep(q, sv.get(0));
                }
                case "stay" -> {
                    String[] a = st.target.split(" ");
                    try {
                        double x = Double.parseDouble(a[0]), y = Double.parseDouble(a[1]), z = Double.parseDouble(a[2]);
                        double r = Double.parseDouble(a[3]);
                        ServerPlayer inside = null;
                        for (ServerPlayer p : sv) if (p.distanceToSqr(x, y, z) <= r * r) inside = p;
                        if (inside != null) {
                            st.progress++;
                            changed = true;
                            for (ServerPlayer p : sv) {
                                if (p.distanceToSqr(x, y, z) <= r * r) {
                                    p.displayClientMessage(Component.literal("Тримайся в зоні: " + st.progress + "/" + st.count), true);
                                }
                            }
                            if (st.progress >= st.count) finishStep(q, inside);
                        } else if (st.progress > 0) {
                            st.progress = 0;
                            changed = true;
                        }
                    } catch (Exception ignored) {
                    }
                }
                case "reach" -> {
                    String[] a = st.target.split(" ");
                    try {
                        double x = Double.parseDouble(a[0]), y = Double.parseDouble(a[1]), z = Double.parseDouble(a[2]);
                        double r = a.length > 3 ? Double.parseDouble(a[3]) : 3.0;
                        for (ServerPlayer p : sv) {
                            if (p.distanceToSqr(x, y, z) <= r * r) {
                                st.progress = st.count;
                                changed = true;
                                finishStep(q, p);
                                break;
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
                default -> {}
            }
        }
        if (changed) syncAll();
    }

    /** End of a round: unfinished quests start from zero again; finished ones stay finished. */
    public static void endRound(MinecraftServer s) {
        server = s;
        for (Quest q : QUESTS.values()) resetProgress(q);
        clearCrosses();
        syncAll();
    }

    private static void resetProgress(Quest q) {
        q.cur = 0;
        for (Step st : q.steps) { st.progress = 0; st.seen.clear(); }
    }

    // ---------------------------------------------------------------- sync

    private static String stepText(Step s) {
        String custom = s.text == null ? "" : s.text;
        String base = !custom.isEmpty() ? custom.replace("%", "%%") : switch (s.type) {
            case "click_frame" -> "ПКМ по рамках з предметом " + nice(s.target);
            case "click_block" -> "ПКМ по блоку " + nice(s.target);
            case "collect" -> "Зібрати " + nice(s.target);
            case "generator" -> "Полагодити генератори";
            case "lever" -> "Смикнути важіль";
            case "rockets" -> "Запустити сигнальні ракети";
            case "stun" -> "Оглушити маніяка";
            case "escape" -> "Втекти на вертольоті";
            case "survive" -> "Вижити (секунд)";
            case "reach" -> "Дійти до точки " + s.target;
            case "stay" -> {
                String[] a = s.target.split(" ");
                yield a.length < 4 ? s.target : "Простояти " + s.count + " с у точці " + a[0] + " " + a[1] + " " + a[2] + " (радіус " + a[3] + ")";
            }
            case "talk" -> "Поговорити з " + NpcManager.displayName(s.target);
            case "take_frame" -> "Взяти з рамок предмети " + nice(s.target);
            case "deliver" -> {
                String[] a = s.target.split(" ");
                yield a.length < 5 ? s.target : "Принести " + nice(a[0]) + " у точку " + a[1] + " " + a[2] + " " + a[3] + " (радіус " + a[4] + ")";
            }
            default -> s.type;
        };
        if (s.prizeText != null && !s.prizeText.isEmpty()) base = base + " — приз: " + s.prizeText.replace("%", "%%");
        return s.count > 1 ? base + " (%d/%d)" : base;
    }

    private static String nice(String target) {
        return target.startsWith("#") ? "з міткою «" + target.substring(1) + "»" : target.replace("minecraft:", "");
    }

    private static QuestView view(Quest q) {
        List<QuestView.Step> steps = new ArrayList<>();
        for (int i = 0; i < q.steps.size(); i++) {
            Step s = q.steps.get(i);
            int status = q.done || i < q.cur ? 2 : i == q.cur ? 1 : 0;
            int shown = status == 2 ? s.count : status == 1 ? s.progress : 0;
            String text = stepText(s);
            if (s.count > 1) text = String.format(text, shown, s.count);
            steps.add(new QuestView.Step(text, status));
        }
        return new QuestView(q.id, q.title, q.desc, q.rewardText, q.done, steps);
    }

    private static List<QuestView> views() {
        List<QuestView> list = new ArrayList<>();
        for (Quest q : QUESTS.values()) list.add(view(q));
        return list;
    }

    public static void sync(ServerPlayer player) {
        ManikNetwork.sendQuestSync(player, views());
    }

    public static void syncAll() {
        if (server == null) return;
        List<QuestView> list = views();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) ManikNetwork.sendQuestSync(p, list);
    }

    /** The J key: only a living survivor during a round gets the menu. */
    public static void onOpenRequest(ServerPlayer player) {
        if (!isActive(player)) return;
        sync(player);
        ManikNetwork.sendQuestOpen(player);
    }

    // ---------------------------------------------------------------- command

    private static com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> ids() {
        return (c, b) -> SharedSuggestionProvider.suggest(QUESTS.keySet(), b);
    }


    private static List<String> itemNames() {
        List<String> out = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            out.add(id.getNamespace().equals("minecraft") ? id.getPath() : id.toString());
        }
        return out;
    }

    private static List<String> blockNames() {
        List<String> out = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            out.add(id.getNamespace().equals("minecraft") ? id.getPath() : id.toString());
        }
        return out;
    }

    /** Tab hints for /quest step: the type first, then what each type needs (items, blocks, your coordinates). */
    private static com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> stepHints() {
        return (ctx, b) -> {
            String rem = b.getRemaining();
            if (rem.contains("|")) return b.buildFuture();
            int sp = rem.lastIndexOf(' ');
            String cur = rem.substring(sp + 1).toLowerCase(Locale.ROOT);
            String[] done = rem.substring(0, sp + 1).isBlank() ? new String[0] : rem.substring(0, sp + 1).trim().split("\\s+");
            com.mojang.brigadier.suggestion.SuggestionsBuilder nb = b.createOffset(b.getStart() + sp + 1);
            Vec3 pos = ctx.getSource().getPosition();
            List<String> x = List.of(String.valueOf((int) Math.floor(pos.x)));
            List<String> y = List.of(String.valueOf((int) Math.floor(pos.y)));
            List<String> z = List.of(String.valueOf((int) Math.floor(pos.z)));
            List<String> opts = new ArrayList<>();
            int idx = done.length;
            if (idx == 0) {
                opts.addAll(TYPES);
            } else {
                String type = done[0];
                switch (type) {
                    case "click_frame", "collect", "take_frame" -> {
                        if (idx == 1) opts.addAll(itemNames());
                        else if (idx == 2) opts.addAll(List.of("1", "3", "5", "10"));
                        else opts.add("|");
                    }
                    case "click_block" -> {
                        if (idx == 1) opts.addAll(blockNames());
                        else if (idx == 2) opts.addAll(List.of("1", "3", "5", "10"));
                        else opts.add("|");
                    }
                    case "reach" -> {
                        if (idx == 1) opts.addAll(x);
                        else if (idx == 2) opts.addAll(y);
                        else if (idx == 3) opts.addAll(z);
                        else if (idx == 4) opts.addAll(List.of("2", "3", "5", "10"));
                        else opts.add("|");
                    }
                    case "stay" -> {
                        if (idx == 1) opts.addAll(x);
                        else if (idx == 2) opts.addAll(y);
                        else if (idx == 3) opts.addAll(z);
                        else if (idx == 4) opts.addAll(List.of("2", "3", "5", "10"));
                        else if (idx == 5) opts.addAll(List.of("10", "30", "60", "120"));
                        else opts.add("|");
                    }
                    case "deliver" -> {
                        if (idx == 1) opts.addAll(itemNames());
                        else if (idx == 2) opts.addAll(x);
                        else if (idx == 3) opts.addAll(y);
                        else if (idx == 4) opts.addAll(z);
                        else if (idx == 5) opts.addAll(List.of("2", "3", "5", "10"));
                        else if (idx == 6) opts.addAll(List.of("1", "3", "5", "10"));
                        else opts.add("|");
                    }
                    case "talk" -> {
                        if (idx == 1) opts.addAll(NpcManager.ids());
                        else if (idx == 2) opts.addAll(List.of("1", "2", "3"));
                        else opts.add("|");
                    }
                    case "survive" -> {
                        if (idx == 1) opts.addAll(List.of("30", "60", "120", "300"));
                        else opts.add("|");
                    }
                    default -> {
                        if (idx == 1) opts.addAll(List.of("1", "2", "3", "5"));
                        else opts.add("|");
                    }
                }
            }
            for (String o : opts) if (o.toLowerCase(Locale.ROOT).startsWith(cur)) nb.suggest(o);
            return nb.buildFuture();
        };
    }

    private static Quest find(CommandSourceStack src, String id) {
        Quest q = QUESTS.get(id);
        if (q == null) src.sendFailure(Component.literal("Квесту «" + id + "» немає. /quest list"));
        return q;
    }

    private static void ok(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("quest")
                .requires(QuestAdmin::canUse)
                .executes(ctx -> {
                    ok(ctx.getSource(), "/quest add|desc|step|unstep|reward|rewardtext|remove|done|reset|list|mark|unmark|give. "
                            + "Типи кроків: " + String.join(", ", TYPES));
                    return 1;
                })
                .then(Commands.literal("add").then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("title", StringArgumentType.greedyString()).executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "id");
                            if (QUESTS.containsKey(id)) {
                                ctx.getSource().sendFailure(Component.literal("Квест з таким id уже є."));
                                return 0;
                            }
                            Quest q = new Quest();
                            q.id = id;
                            q.title = StringArgumentType.getString(ctx, "title");
                            QUESTS.put(id, q);
                            save();
                            syncAll();
                            for (ServerPlayer p : survivors()) ManikNetwork.sendQuestToast(p, 0, q.title);
                            ok(ctx.getSource(), "Квест додано. Тепер додай кроки: /quest step " + id + " <тип> ...");
                            return 1;
                        }))))
                .then(Commands.literal("desc").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            q.desc = StringArgumentType.getString(ctx, "text");
                            save(); syncAll();
                            ok(ctx.getSource(), "Опис змінено.");
                            return 1;
                        }))))
                .then(Commands.literal("step").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("args", StringArgumentType.greedyString()).suggests(stepHints()).executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            String full = StringArgumentType.getString(ctx, "args");
                            int bar = full.indexOf('|');
                            String err = addStep(q, (bar >= 0 ? full.substring(0, bar) : full).trim().split("\\s+"));
                            if (err == null && bar >= 0) q.steps.get(q.steps.size() - 1).text = full.substring(bar + 1).trim();
                            if (err != null) {
                                ctx.getSource().sendFailure(Component.literal(err));
                                return 0;
                            }
                            save(); syncAll();
                            ok(ctx.getSource(), "Крок додано (усього кроків: " + q.steps.size() + ").");
                            return 1;
                        }))))
                .then(Commands.literal("steptext").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                                    Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                                    if (q == null) return 0;
                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n");
                                    if (n > q.steps.size()) {
                                        ctx.getSource().sendFailure(Component.literal("У квесті лише кроків: " + q.steps.size()));
                                        return 0;
                                    }
                                    String t = StringArgumentType.getString(ctx, "text").trim();
                                    q.steps.get(n - 1).text = t.equals("-") ? "" : t;
                                    save(); syncAll();
                                    ok(ctx.getSource(), t.equals("-") ? "Опис кроку скинуто." : "Опис кроку змінено.");
                                    return 1;
                                })))))
                .then(Commands.literal("stepreward").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                .then(Commands.argument("command", StringArgumentType.greedyString()).executes(ctx -> {
                                    Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                                    if (q == null) return 0;
                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n");
                                    if (n > q.steps.size()) {
                                        ctx.getSource().sendFailure(Component.literal("У квесті лише кроків: " + q.steps.size()));
                                        return 0;
                                    }
                                    String c = StringArgumentType.getString(ctx, "command").trim();
                                    q.steps.get(n - 1).prize = c.equals("-") ? "" : c;
                                    save();
                                    ok(ctx.getSource(), c.equals("-") ? "Приз кроку прибрано." : "Приз кроку збережено (@w = хто закрив крок).");
                                    return 1;
                                })))))
                .then(Commands.literal("stepprize").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                                    Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                                    if (q == null) return 0;
                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n");
                                    if (n > q.steps.size()) {
                                        ctx.getSource().sendFailure(Component.literal("У квесті лише кроків: " + q.steps.size()));
                                        return 0;
                                    }
                                    String t = StringArgumentType.getString(ctx, "text").trim();
                                    q.steps.get(n - 1).prizeText = t.equals("-") ? "" : t;
                                    save(); syncAll();
                                    ok(ctx.getSource(), "Текст призу кроку змінено.");
                                    return 1;
                                })))))
                .then(Commands.literal("unstep").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            if (!q.steps.isEmpty()) q.steps.remove(q.steps.size() - 1);
                            resetProgress(q);
                            save(); syncAll();
                            ok(ctx.getSource(), "Останній крок видалено.");
                            return 1;
                        })))
                .then(Commands.literal("reward").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("command", StringArgumentType.greedyString()).executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            q.reward = StringArgumentType.getString(ctx, "command");
                            save();
                            ok(ctx.getSource(), "Команда нагороди збережена (@w = той, хто виконав останній крок).");
                            return 1;
                        }))))
                .then(Commands.literal("rewardtext").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            q.rewardText = StringArgumentType.getString(ctx, "text");
                            save(); syncAll();
                            ok(ctx.getSource(), "Текст нагороди змінено.");
                            return 1;
                        }))))
                .then(Commands.literal("remove").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .executes(ctx -> {
                            if (QUESTS.remove(StringArgumentType.getString(ctx, "id")) == null) {
                                ctx.getSource().sendFailure(Component.literal("Такого квесту немає."));
                                return 0;
                            }
                            save(); syncAll();
                            ok(ctx.getSource(), "Квест видалено.");
                            return 1;
                        })))
                .then(Commands.literal("done").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            q.done = true;
                            save(); syncAll();
                            ok(ctx.getSource(), "Квест позначено пройденим (нагорода не видається).");
                            return 1;
                        })))
                .then(Commands.literal("reset").then(Commands.argument("id", StringArgumentType.word()).suggests(ids())
                        .executes(ctx -> {
                            Quest q = find(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                            if (q == null) return 0;
                            q.done = false;
                            resetProgress(q);
                            save(); syncAll();
                            ok(ctx.getSource(), "Квест знову активний, прогрес 0.");
                            return 1;
                        })))
                .then(Commands.literal("list").executes(ctx -> {
                    if (QUESTS.isEmpty()) ok(ctx.getSource(), "Квестів немає.");
                    for (Quest q : QUESTS.values()) {
                        ok(ctx.getSource(), q.id + ": " + q.title + (q.done ? " [пройдено]" : "")
                                + " — кроків: " + q.steps.size() + (q.steps.isEmpty() ? " (додай кроки!)" : ""));
                    }
                    return 1;
                }))
                .then(Commands.literal("mark").then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ItemStack stack = p.getMainHandItem();
                    if (stack.isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("Візьми предмет у руку."));
                        return 0;
                    }
                    String name = StringArgumentType.getString(ctx, "name");
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MARK_KEY, name));
                    ok(ctx.getSource(), "Предмети в руці тепер мають мітку «" + name + "». У квесті: #" + name);
                    return 1;
                })))
                .then(Commands.literal("give").then(Commands.argument("mark", StringArgumentType.word())
                        .then(Commands.argument("args", StringArgumentType.greedyString()).suggests((c, b) -> {
                            String rem = b.getRemaining();
                            int sp = rem.lastIndexOf(' ');
                            com.mojang.brigadier.suggestion.SuggestionsBuilder nb = b.createOffset(b.getStart() + sp + 1);
                            String cur = rem.substring(sp + 1).toLowerCase(Locale.ROOT);
                            boolean first = sp < 0;
                            for (String o : first ? itemNames() : List.of("1", "5", "16", "64")) {
                                if (o.toLowerCase(Locale.ROOT).startsWith(cur)) nb.suggest(o);
                            }
                            return nb.buildFuture();
                        }).executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String[] a = StringArgumentType.getString(ctx, "args").trim().split("\\s+");
                            String itemId = a[0].contains(":") ? a[0] : "minecraft:" + a[0];
                            Identifier id = Identifier.tryParse(itemId);
                            if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                                ctx.getSource().sendFailure(Component.literal("Невідомий предмет: " + itemId));
                                return 0;
                            }
                            int count = 1;
                            try {
                                if (a.length > 1) count = Integer.parseInt(a[1]);
                            } catch (NumberFormatException e) {
                                ctx.getSource().sendFailure(Component.literal("Кількість має бути числом."));
                                return 0;
                            }
                            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id), 1);
                            count = Math.max(1, Math.min(count, stack.getMaxStackSize()));
                            stack.setCount(count);
                            String mark = StringArgumentType.getString(ctx, "mark");
                            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MARK_KEY, mark));
                            if (!p.getInventory().add(stack)) p.drop(stack, false);
                            ok(ctx.getSource(), "Видано " + count + " x " + itemId + " з міткою «" + mark + "».");
                            return 1;
                        }))))
                .then(Commands.literal("unmark").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ItemStack stack = p.getMainHandItem();
                    if (stack.isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("Візьми предмет у руку."));
                        return 0;
                    }
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(MARK_KEY));
                    CustomData data = stack.get(DataComponents.CUSTOM_DATA);
                    if (data != null && data.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
                    ok(ctx.getSource(), "Мітку знято.");
                    return 1;
                }));
    }

    /** args: type, then the type's own arguments. Returns an error text or null. */
    private static String addStep(Quest q, String[] a) {
        if (a.length == 0 || !TYPES.contains(a[0])) return "Тип кроку: " + String.join(", ", TYPES);
        Step s = new Step();
        s.type = a[0];
        try {
            switch (a[0]) {
                case "click_frame", "collect", "take_frame" -> {
                    if (a.length < 2) return "Формат: " + a[0] + " <предмет або #мітка> [кількість]";
                    s.target = a[1].contains(":") || a[1].startsWith("#") ? a[1] : "minecraft:" + a[1];
                    if (!s.target.startsWith("#")
                            && !BuiltInRegistries.ITEM.containsKey(Identifier.tryParse(s.target))) {
                        return "Невідомий предмет: " + s.target;
                    }
                    s.count = a.length > 2 ? Integer.parseInt(a[2]) : 1;
                }
                case "talk" -> {
                    if (a.length < 2) return "Формат: talk <id NPC> [скільки гравців]";
                    if (!NpcManager.exists(a[1])) return "NPC «" + a[1] + "» немає. /npc list";
                    s.target = a[1];
                    s.count = a.length > 2 ? Integer.parseInt(a[2]) : 1;
                }
                case "click_block" -> {
                    if (a.length < 2) return "Формат: click_block <блок> [кількість]";
                    s.target = a[1].contains(":") ? a[1] : "minecraft:" + a[1];
                    if (!BuiltInRegistries.BLOCK.containsKey(Identifier.tryParse(s.target))) return "Невідомий блок: " + s.target;
                    s.count = a.length > 2 ? Integer.parseInt(a[2]) : 1;
                }
                case "deliver" -> {
                    if (a.length < 6) return "Формат: deliver <предмет або #мітка> <x> <y> <z> <радіус> [кількість]";
                    String item = a[1].contains(":") || a[1].startsWith("#") ? a[1] : "minecraft:" + a[1];
                    if (!item.startsWith("#") && !BuiltInRegistries.ITEM.containsKey(Identifier.tryParse(item))) {
                        return "Невідомий предмет: " + item;
                    }
                    Double.parseDouble(a[2]); Double.parseDouble(a[3]); Double.parseDouble(a[4]);
                    s.target = item + " " + a[2] + " " + a[3] + " " + a[4] + " " + Double.parseDouble(a[5]);
                    s.count = a.length > 6 ? Integer.parseInt(a[6]) : 1;
                }
                case "reach" -> {
                    if (a.length < 4) return "Формат: reach <x> <y> <z> [радіус]";
                    Double.parseDouble(a[1]); Double.parseDouble(a[2]); Double.parseDouble(a[3]);
                    s.target = a[1] + " " + a[2] + " " + a[3] + (a.length > 4 ? " " + Double.parseDouble(a[4]) : " 3");
                    s.count = 1;
                }
                case "stay" -> {
                    if (a.length < 6) return "Формат: stay <x> <y> <z> <радіус> <секунд>";
                    Double.parseDouble(a[1]); Double.parseDouble(a[2]); Double.parseDouble(a[3]);
                    s.target = a[1] + " " + a[2] + " " + a[3] + " " + Double.parseDouble(a[4]);
                    s.count = Integer.parseInt(a[5]);
                }
                default -> s.count = a.length > 1 ? Integer.parseInt(a[1]) : 1;
            }
        } catch (NumberFormatException e) {
            return "Число введено неправильно.";
        }
        if (s.count < 1 || s.count > 100000) return "Кількість має бути від 1 до 100000.";
        q.steps.add(s);
        resetProgress(q);
        return null;
    }

    private static List<String> knownMarks() {
        Set<String> marks = new java.util.TreeSet<>();
        for (Quest q : QUESTS.values()) {
            for (Step st : q.steps) {
                for (String part : st.target.split(" ")) if (part.startsWith("#") && part.length() > 1) marks.add(part.substring(1));
            }
        }
        return new ArrayList<>(marks);
    }

    /** /givemark <targets> <item> <mark> [count]: gives marked items to @a, @p, @s, @e, names... (@w inside quest rewards). */
    public static LiteralArgumentBuilder<CommandSourceStack> giveMarkCommand() {
        return Commands.literal("givemark")
                .requires(QuestAdmin::canUse)
                .then(Commands.argument("targets", net.minecraft.commands.arguments.EntityArgument.entities())
                .then(Commands.argument("args", StringArgumentType.greedyString()).suggests((c, b) -> {
                    String rem = b.getRemaining();
                    int sp = rem.lastIndexOf(' ');
                    com.mojang.brigadier.suggestion.SuggestionsBuilder nb = b.createOffset(b.getStart() + sp + 1);
                    String cur = rem.substring(sp + 1).toLowerCase(Locale.ROOT);
                    int idx = rem.substring(0, sp + 1).isBlank() ? 0 : rem.substring(0, sp + 1).trim().split("\\s+").length;
                    List<String> opts = idx == 0 ? itemNames() : idx == 1 ? knownMarks() : idx == 2 ? List.of("1", "5", "16", "64") : List.of();
                    for (String o : opts) if (o.toLowerCase(Locale.ROOT).startsWith(cur)) nb.suggest(o);
                    return nb.buildFuture();
                }).executes(ctx -> {
                    String[] a = StringArgumentType.getString(ctx, "args").trim().split("\\s+");
                    if (a.length < 2) {
                        ctx.getSource().sendFailure(Component.literal("Формат: /givemark <цілі> <предмет> <мітка> [кількість]"));
                        return 0;
                    }
                    String itemId = a[0].contains(":") ? a[0] : "minecraft:" + a[0];
                    Identifier id = Identifier.tryParse(itemId);
                    if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                        ctx.getSource().sendFailure(Component.literal("Невідомий предмет: " + itemId));
                        return 0;
                    }
                    int count;
                    try {
                        count = a.length > 2 ? Integer.parseInt(a[2]) : 1;
                    } catch (NumberFormatException e) {
                        ctx.getSource().sendFailure(Component.literal("Кількість має бути числом."));
                        return 0;
                    }
                    String mark = a[1].startsWith("#") ? a[1].substring(1) : a[1];
                    int given = 0;
                    int stackCount = 1;
                    for (Entity e : net.minecraft.commands.arguments.EntityArgument.getEntities(ctx, "targets")) {
                        if (!(e instanceof ServerPlayer p)) continue;
                        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id), 1);
                        stackCount = Math.max(1, Math.min(count, stack.getMaxStackSize()));
                        stack.setCount(stackCount);
                        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MARK_KEY, mark));
                        if (!p.getInventory().add(stack)) p.drop(stack, false);
                        given++;
                    }
                    if (given == 0) {
                        ctx.getSource().sendFailure(Component.literal("Немає гравців серед цілей."));
                        return 0;
                    }
                    final int shown = stackCount, who = given;
                    ok(ctx.getSource(), "Видано " + shown + " x " + itemId + " з міткою «" + mark + "» гравцям: " + who);
                    return who;
                })));
    }

    private QuestManager() {}
}

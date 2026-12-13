package com.grinandrij80blip.manik;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;

/** /models old|new: which set of maniac 3D models everybody sees (old low-res or new hi-res). */
public final class ModelStyle {
    private static final String FILE = "manik_old_models.txt";
    private static boolean legacy;

    public static void load(net.minecraft.server.MinecraftServer server) {
        legacy = WorldSetting.load(server, FILE, false);
    }

    public static boolean isLegacy() {
        return legacy;
    }

    public static void setLegacy(net.minecraft.server.MinecraftServer server, boolean value) {
        legacy = value;
        WorldSetting.save(server, FILE, value);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("models")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Моделі маніяків: "
                            + (legacy ? "старі (16 px)" : "нові (64 px)") + ". Змінити: /models old або /models new"), false);
                    return 1;
                })
                .then(Commands.argument("style", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("old", "new"), b))
                        .executes(ctx -> {
                            String v = StringArgumentType.getString(ctx, "style").toLowerCase();
                            if (v.equals("old") || v.equals("старі")) setLegacy(ctx.getSource().getServer(), true);
                            else if (v.equals("new") || v.equals("нові")) setLegacy(ctx.getSource().getServer(), false);
                            else {
                                ctx.getSource().sendFailure(Component.literal("Використай: /models old або /models new"));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("Моделі маніяків: "
                                    + (legacy ? "старі (16 px)" : "нові (64 px)")), true);
                            return 1;
                        }));
    }

    private ModelStyle() {}
}

package com.grinandrij80blip.manik;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;

import java.util.Set;

/**
 * /items3d on|off: swaps the model of MANIK items between the flat sprite and a 3D model.
 * It works through the item_model component, which is rewritten on the items in player inventories.
 */
public final class Items3D {
    private static final Set<String> NAMES = Set.of("medkit", "canister", "crowbar", "stun_gun", "wrench",
            "macadamia", "hay", "smoker", "mini_hive", "feather_bow", "candle_item", "dagger", "honey_bottle",
            "clown_hammer", "mark_glove", "tripwire",
            "flashlight", "headlamp");
    private static final String FILE = "manik_items3d.txt";
    private static boolean enabled;

    public static void load(net.minecraft.server.MinecraftServer server) {
        enabled = WorldSetting.load(server, FILE, false);
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % 10 == 0) apply(player);
    }

    public static void apply(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            Identifier key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!ManikMod.MOD_ID.equals(key.getNamespace()) || !NAMES.contains(key.getPath())) continue;
            Identifier want = enabled ? Identifier.parse(ManikMod.MOD_ID + ":" + key.getPath() + "_3d") : key;
            if (!want.equals(stack.get(DataComponents.ITEM_MODEL))) stack.set(DataComponents.ITEM_MODEL, want);
        }
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("items3d")
                .requires(MainControl::canUse)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("3D-предмети: "
                            + (enabled ? "УВІМКНЕНО" : "вимкнено") + ". /items3d on або /items3d off"), false);
                    return 1;
                })
                .then(Commands.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                .then(Commands.literal("off").executes(ctx -> set(ctx.getSource(), false)));
    }

    private static int set(CommandSourceStack source, boolean value) {
        enabled = value;
        WorldSetting.save(source.getServer(), FILE, value);
        for (ServerPlayer p : source.getServer().getPlayerList().getPlayers()) apply(p);
        source.sendSuccess(() -> Component.literal(value ? "3D-предмети увімкнено." : "3D-предмети вимкнено."), true);
        return 1;
    }

    private Items3D() {}
}

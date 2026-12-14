package com.grinandrij80blip.manik;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

import java.util.HashMap;
import java.util.Map;

/** Server side of the flashlights: moves the light blocks along the beams and wears the batteries out. */
public final class FlashlightManager {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Light blocks that are in the world right now, with their brightness. */
    private static Map<GlobalPos, Integer> placed = new HashMap<>();
    private static int ticks;

    public static boolean isUsed(ServerLevel level, BlockPos pos) {
        return placed.containsKey(GlobalPos.of(level.dimension(), pos));
    }

    /** Durability: the hand flashlight loses 1 every half second while on, the headlamp 2 while worn. */
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ManikItems.HEADLAMP.get())) FlashlightItem.setOn(head, true);
        // a headlamp that was taken off goes dark
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ManikItems.HEADLAMP.get())) FlashlightItem.setOn(stack, false);
        }
        if (player.tickCount % 10 != 0 || player.isSpectator() || player.getAbilities().instabuild) return;
        if (head.is(ManikItems.HEADLAMP.get())) wear(player, head, 2);
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ManikItems.FLASHLIGHT.get()) && FlashlightItem.isOn(stack)) wear(player, stack, 1);
        }
    }

    private static void wear(ServerPlayer player, ItemStack stack, int amount) {
        int damage = stack.getDamageValue() + amount;
        if (damage >= stack.getMaxDamage()) {
            stack.shrink(1);
            Sfx.at(player, SoundEvents.ITEM_BREAK, 0.8F, 1.2F);
        } else {
            stack.setDamageValue(damage);
        }
    }

    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        if (++ticks % 2 != 0) return;
        MinecraftServer server = event.server();
        Map<GlobalPos, Integer> wanted = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ManikItems.HEADLAMP.get())) headBeam(player, wanted);
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (stack.is(ManikItems.FLASHLIGHT.get()) && FlashlightItem.isOn(stack)) {
                    handBeam(player, wanted);
                    break;
                }
            }
        }
        apply(server, wanted);
    }

    /** A narrow beam: a bright spot where it lands and a weaker trail back to the player. */
    private static void handBeam(ServerPlayer player, Map<GlobalPos, Integer> out) {
        Vec3 look = player.getLookAngle();
        double end = length(player, look, 16.0D);
        point(player, look, end, 12, out);
        point(player, look, end * 0.65D, 9, out);
        point(player, look, end * 0.35D, 7, out);
        point(player, look, Math.min(1.5D, end), 5, out);
    }

    /** Longer and wider: a stronger middle beam and four side beams. */
    private static void headBeam(ServerPlayer player, Map<GlobalPos, Integer> out) {
        Vec3 look = player.getLookAngle();
        double end = length(player, look, 26.0D);
        point(player, look, end, 15, out);
        point(player, look, end * 0.7D, 13, out);
        point(player, look, end * 0.45D, 11, out);
        point(player, look, end * 0.22D, 9, out);
        point(player, look, Math.min(1.5D, end), 7, out);
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        float[][] sides = {{-22.0F, 0.0F}, {22.0F, 0.0F}, {0.0F, -12.0F}, {0.0F, 12.0F}};
        for (float[] side : sides) {
            Vec3 dir = Vec3.directionFromRotation(Math.max(-90.0F, Math.min(90.0F, pitch + side[1])), yaw + side[0]);
            point(player, dir, length(player, dir, 20.0D), 11, out);
        }
    }

    private static double length(ServerPlayer player, Vec3 dir, double range) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(dir.scale(range)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye);
    }

    /** Puts a light in the free block at this distance, or the nearest one back towards the player. */
    private static void point(ServerPlayer player, Vec3 dir, double distance, int brightness,
                              Map<GlobalPos, Integer> out) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        for (double d = distance - 0.5D; d > -1.0D; d -= 0.75D) {
            BlockPos pos = BlockPos.containing(eye.add(dir.scale(Math.max(0.0D, d))));
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.is(ManikBlocks.FLASHLIGHT_GLOW.get())) {
                out.merge(GlobalPos.of(level.dimension(), pos), brightness, Math::max);
                return;
            }
        }
    }

    private static void apply(MinecraftServer server, Map<GlobalPos, Integer> wanted) {
        Map<GlobalPos, Integer> old = placed;
        placed = wanted;
        for (GlobalPos where : old.keySet()) {
            if (!wanted.containsKey(where)) remove(server, where);
        }
        wanted.forEach((where, brightness) -> {
            if (brightness.equals(old.get(where))) return;
            ServerLevel level = server.getLevel(where.dimension());
            if (level == null) return;
            BlockState state = level.getBlockState(where.pos());
            if (state.isAir() || state.is(ManikBlocks.FLASHLIGHT_GLOW.get())) {
                level.setBlock(where.pos(), ManikBlocks.FLASHLIGHT_GLOW.get().defaultBlockState()
                        .setValue(FlashlightGlowBlock.LEVEL, brightness), FLAGS);
            }
        });
    }

    private static void remove(MinecraftServer server, GlobalPos where) {
        ServerLevel level = server.getLevel(where.dimension());
        if (level != null && level.getBlockState(where.pos()).is(ManikBlocks.FLASHLIGHT_GLOW.get())) {
            level.setBlock(where.pos(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    /** Takes every light away, so none is saved with the world. */
    public static void clearAll(MinecraftServer server) {
        apply(server, new HashMap<>());
    }

    private FlashlightManager() {}
}

package com.grinandrij80blip.manik;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Right-click an item frame with a slimeball: the frame is smeared with slime and becomes
 * invulnerable. Its item can no longer be taken out, rotated or replaced, and the frame cannot be broken.
 */
public final class FrameGuard {
    public static final String TAG = "manik_slimed";

    private static boolean slimed(net.minecraft.world.entity.Entity e) {
        return e instanceof ItemFrame && e.getTags().contains(TAG);
    }

    /** Hitting a slimed frame does nothing. */
    public static boolean onAttack(AttackEntityEvent event) {
        if (slimed(event.getTarget())) return true;
        if (event.getTarget() instanceof ItemFrame frame && event.getEntity() instanceof ServerPlayer player) {
            return QuestManager.onFrameTake(player, frame);
        }
        return false;
    }

    /** Rotating or filling a slimed frame is blocked; a slimeball smears a new one. */
    public static boolean onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof ItemFrame frame) || !(event.getEntity() instanceof ServerPlayer player)) {
            return false;
        }
        QuestManager.onFrameClick(player, frame);
        if (slimed(frame)) return true;
        ItemStack slime = player.getMainHandItem().is(Items.SLIME_BALL) ? player.getMainHandItem()
                : player.getOffhandItem().is(Items.SLIME_BALL) ? player.getOffhandItem() : ItemStack.EMPTY;
        if (slime.isEmpty()) return false;
        frame.addTag(TAG);
        frame.setInvulnerable(true);
        if (!player.isCreative()) slime.shrink(1);
        if (frame.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ITEM_SLIME, frame.getX(), frame.getY(), frame.getZ(), 18, 0.25, 0.25, 0.25, 0.05);
            level.playSound(null, frame.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        player.displayClientMessage(Component.literal("Рамку змащено слизом: вона невразлива."), true);
        return true;
    }

    public static boolean onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        return event.getEntity() instanceof ServerPlayer && slimed(event.getTarget());
    }

    private FrameGuard() {}
}

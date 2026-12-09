package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gives every living survivor the custom jointed body during a round (the real player is made invisible).
 * It looks like the normal player; "/models old|new" only affects the maniacs.
 */
public final class SurvivorBodyManager {
    private static final Map<UUID, SurvivorBodyEntity> BODIES = new HashMap<>();

    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        boolean wanted = GameConfig.isRunning()
                && player.isAlive()
                && !player.isSpectator()
                && !player.getTags().contains("manik_killer")
                && (player.getTags().contains("manik_survivor") || ExtraManiacs.isMinion(player));
        boolean minion = ExtraManiacs.isMinion(player);
        UUID id = player.getUUID();
        if (!wanted) {
            removeBody(player);
            return;
        }

        SurvivorBodyEntity body = BODIES.get(id);
        if (body != null && (body instanceof MinionBodyEntity) != minion) {
            body.discard();
            body = null;
        }
        if (body == null || body.isRemoved() || body.level() != level) {
            if (body != null) body.discard();
            body = minion ? new MinionBodyEntity(ManikEntities.MINION_BODY.get(), level)
                    : new SurvivorBodyEntity(ManikEntities.SURVIVOR_BODY.get(), level);
            body.setOwnerId(player.getId());
            body.setPos(player.getX(), player.getY(), player.getZ());
            level.addFreshEntity(body);
            BODIES.put(id, body);
        }
        body.setPos(player.getX(), player.getY(), player.getZ());
        body.setYRot(player.getYRot());
        body.setXRot(player.getXRot());
        body.setYHeadRot(player.getYHeadRot());
        body.setLegacy(ModelStyle.isLegacy());

        if (player.tickCount % 10 == 0 || !player.hasEffect(MobEffects.INVISIBILITY)) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false, false));
        }
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) removeBody(player);
    }

    public static void removeBody(ServerPlayer player) {
        SurvivorBodyEntity body = BODIES.remove(player.getUUID());
        if (body != null) {
            body.discard();
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    private SurvivorBodyManager() {}
}

package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A survivor hears their own heartbeat when a maniac is near: closer means louder and faster. */
public final class HeartbeatManager {
    private static final double RANGE = 28.0D;
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 2 != 0) return;
        if (!GameConfig.isRunning() || !player.isAlive() || player.isSpectator()
                || !player.getTags().contains("manik_survivor")) {
            NEXT.remove(player.getUUID());
            return;
        }
        double best = RANGE * RANGE;
        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
            if (other == player || other.level() != player.level() || !other.isAlive()
                    || !other.getTags().contains("manik_killer")) continue;
            best = Math.min(best, other.distanceToSqr(player));
        }
        if (best >= RANGE * RANGE) {
            NEXT.remove(player.getUUID());
            return;
        }
        double near = 1.0D - Math.sqrt(best) / RANGE;           // 0 far .. 1 very close
        long now = player.level().getGameTime();
        long due = NEXT.getOrDefault(player.getUUID(), 0L);
        if (now < due) return;
        int interval = (int) Math.round(32 - 20 * near);        // 32 ticks far, 12 ticks very close
        NEXT.put(player.getUUID(), now + interval);
        Sfx.toPlayer(player, ManikSounds.HEARTBEAT.get(), (float) (0.25D + 0.75D * near),
                (float) (0.9D + 0.25D * near));
    }

    private HeartbeatManager() {}
}

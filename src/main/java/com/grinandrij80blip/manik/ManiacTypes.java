package com.grinandrij80blip.manik;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Which maniac each player chose for the current round (server side). */
public final class ManiacTypes {
    public static final int BRUTE = 0;
    public static final int CLOWN = 1;
    public static final int BEEKEEPER = 2;
    public static final int ANGEL = 3;

    private static final Map<UUID, Integer> TYPES = new HashMap<>();

    public static int get(Player player) {
        return TYPES.getOrDefault(player.getUUID(), BRUTE);
    }

    public static boolean isClown(Player player) {
        return get(player) == CLOWN;
    }

    /** Player scale of a maniac: the Fallen Angel is low, the others are tall. */
    public static double scale(Player player) {
        int t = get(player);
        if (!ModelStyle.isLegacy()) {
            // New hi-res models: scaled so the eyes sit in the model's head (camera = head level).
            if (t == BRUTE) return 1.2D;
            if (t == CLOWN) return 1.9D;
        }
        return t == ANGEL ? 0.75D : t == BEEKEEPER ? 1.4D : 1.6D;
    }

    /** Walk speed: maniacs are 12% above a survivor; the angel is 15% slower than a survivor on the ground. */
    public static double walkSpeed(Player player) {
        if (get(player) == ANGEL && !(player.getAbilities().flying && !player.onGround())) return 0.085D;
        return 0.112D;
    }

    public static void set(UUID id, int type) {
        TYPES.put(id, type);
    }

    public static void clear() {
        TYPES.clear();
    }

    private ManiacTypes() {}
}

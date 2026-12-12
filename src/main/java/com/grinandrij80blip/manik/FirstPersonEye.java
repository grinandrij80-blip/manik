package com.grinandrij80blip.manik;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;

import java.lang.reflect.Method;

/**
 * Client side: in first person a maniac with a new hi-res model looks out of the model's head. The player's own eye
 * height (hitbox) stays as it was, so the camera is moved to the model's head height every frame.
 */
public final class FirstPersonEye {
    /** Head height above the feet (blocks, standing) of the new models. */
    private static final double NECRO_HEAD = 1.95D;
    private static final double CLOWN_HEAD = 3.05D;

    private static double headEye = -1.0D;
    private static Method setPos;
    private static Method getPos;
    private static boolean reflectionTried;

    public static void register() {
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> update());
        ViewportEvent.ComputeCameraAngles.BUS.addListener(event -> apply(event.getCamera(), event.getPartialTick()));
    }

    private static void update() {
        headEye = -1.0D;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ManiacBodyEntity body) || body.isLegacy() || body.getOwner() != mc.player) continue;
            if (body.getType() == ManikEntities.MANIAC_BODY.get()) headEye = NECRO_HEAD;
            else if (body.getType() == ManikEntities.CLOWN_BODY.get()) headEye = CLOWN_HEAD;
            return;
        }
    }

    private static void findMethods() {
        reflectionTried = true;
        try {
            for (Method m : Camera.class.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (setPos == null && p.length == 3 && p[0] == double.class && p[1] == double.class
                        && p[2] == double.class && m.getReturnType() == void.class
                        && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                    m.setAccessible(true);
                    setPos = m;
                }
                if (getPos == null && p.length == 0 && m.getReturnType() == Vec3.class
                        && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                    m.setAccessible(true);
                    getPos = m;
                }
            }
        } catch (Throwable ignored) {
            setPos = null;
            getPos = null;
        }
    }

    private static void apply(Camera camera, float partialTick) {
        if (headEye < 0.0D) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        if (!reflectionTried) findMethods();
        if (setPos == null || getPos == null) return;
        try {
            Vec3 pos = (Vec3) getPos.invoke(camera);
            // crouching lowers the eyes: keep the same share of the head height
            double ratio = player.getEyeHeight() / (1.62D * player.getScale());
            double y = Mth.lerp(partialTick, player.yo, player.getY()) + headEye * ratio;
            setPos.invoke(camera, pos.x, y, pos.z);
        } catch (Throwable t) {
            setPos = null;
        }
    }

    private FirstPersonEye() {}
}

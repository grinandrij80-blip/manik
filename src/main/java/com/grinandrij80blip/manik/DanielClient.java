package com.grinandrij80blip.manik;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.List;

/** Client side of /daniel: swaps textures in place while the joke is on and puts the originals back when it is off. */
public final class DanielClient {

    /** Entity textures with the face rectangle of the head front (x, y, w, h) and the upscale factor. */
    private record Face(String name, int x, int y, int w, int h, int factor) {}

    private static final List<Face> FACES = List.of(
            new Face("maniac_body", 104, 32, 32, 36, 4),
            new Face("clown_body", 120, 32, 32, 36, 4),
            new Face("angel_body", 24, 24, 24, 24, 2),
            new Face("beekeeper_body", 52, 52, 84, 40, 2));

    private static final List<Identifier> BLOCK_SPRITES = List.of(
            Identifier.parse("manik:block/generator_side"),
            Identifier.parse("manik:block/generator_front"),
            Identifier.parse("manik:block/generator_top"));
    private static final List<String> CELESTIALS = List.of("sun", "moon/full_moon", "moon/waning_gibbous",
            "moon/third_quarter", "moon/waning_crescent", "moon/new_moon", "moon/waxing_crescent",
            "moon/first_quarter", "moon/waxing_gibbous");
    private static final Identifier CELESTIAL_ATLAS = Identifier.parse("minecraft:textures/atlas/celestials.png");

    /** GUI panels: texture name and the size of the grey panel that gets the photo. */
    private record Panel(String name, int w, int h) {}

    private static final List<Panel> PANELS = List.of(
            new Panel("inventory", 176, 166), new Panel("crafting_table", 176, 166),
            new Panel("generic_54", 176, 222), new Panel("furnace", 176, 166),
            new Panel("dispenser", 176, 166), new Panel("hopper", 176, 133),
            new Panel("shulker_box", 176, 167));

    private static byte[][] parts;
    private static int got;
    private static NativeImage photo;
    private static boolean on;
    private static boolean applied;
    private static int tickCounter;

    public static boolean isOn() { return on && photo != null; }

    public static void register() {
        net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            // The atlases are rebuilt by a resource reload (F3+T), so the swap is renewed now and then.
            if (isOn() && ++tickCounter % 200 == 0) apply(true);
        });
    }

    // ------------------------------------------------------------- packets

    public static void onChunk(int index, int total, byte[] data) {
        if (index == 0 || parts == null || parts.length != total) {
            parts = new byte[total][];
            got = 0;
        }
        if (index < 0 || index >= parts.length) return;
        if (parts[index] == null) got++;
        parts[index] = data;
        if (got < parts.length) return;
        int size = 0;
        for (byte[] p : parts) size += p.length;
        byte[] all = new byte[size];
        int pos = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, all, pos, p.length);
            pos += p.length;
        }
        parts = null;
        try {
            if (photo != null) photo.close();
            NativeImage raw = NativeImage.read(all);
            int side = Math.min(raw.getWidth(), raw.getHeight());
            int cx = (raw.getWidth() - side) / 2, cy = (raw.getHeight() - side) / 3;
            NativeImage square = new NativeImage(side, side, false);
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) square.setPixel(x, y, raw.getPixel(cx + x, cy + y));
            }
            raw.close();
            int target = Math.min(side, 1024);
            photo = target == side ? square : scaled(square, target, target, true);
            if (photo != square) square.close();
            if (on) apply(true);
        } catch (Exception ignored) {
        }
    }

    public static void onState(boolean value) {
        on = value;
        apply(value && photo != null);
    }

    // ------------------------------------------------------------- applying

    private static void apply(boolean enable) {
        Minecraft mc = Minecraft.getInstance();
        TextureManager tm = mc.getTextureManager();
        if (!enable && !applied) return;
        for (Face face : FACES) {
            Identifier id = Identifier.parse("manik:textures/entity/" + face.name() + ".png");
            try {
                if (enable) tm.register(id, new DynamicTexture(() -> "manik daniel " + face.name(), faceTexture(mc, id, face)));
                else tm.registerAndLoad(id, new SimpleTexture(id));
            } catch (Exception ignored) {
            }
        }
        try {
            if (enable) buildFace(tm);
            else if (faceBuilt) {
                tm.release(FACE_ID);
                faceBuilt = false;
            }
        } catch (Exception ignored) {
        }
        for (Panel panel : PANELS) {
            Identifier id = Identifier.parse("minecraft:textures/gui/container/" + panel.name() + ".png");
            try {
                if (enable) tm.register(id, new DynamicTexture(() -> "manik daniel " + panel.name(), panelTexture(mc, id, panel)));
                else tm.registerAndLoad(id, new SimpleTexture(id));
            } catch (Exception ignored) {
            }
        }
        patchAtlas(tm, TextureAtlas.LOCATION_BLOCKS, BLOCK_SPRITES, "textures/", enable);
        List<Identifier> sky = CELESTIALS.stream().map(n -> Identifier.parse("minecraft:" + n)).toList();
        patchAtlas(tm, CELESTIAL_ATLAS, sky, "textures/environment/celestial/", enable);
        applied = enable;
    }

    /** The original texture upscaled by the factor, with the photo pasted over the face rectangle. */
    private static NativeImage faceTexture(Minecraft mc, Identifier id, Face face) throws Exception {
        NativeImage base;
        try (InputStream in = mc.getResourceManager().getResourceOrThrow(id).open()) {
            base = NativeImage.read(in);
        }
        int f = face.factor();
        NativeImage out = new NativeImage(base.getWidth() * f, base.getHeight() * f, false);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) out.setPixel(x, y, base.getPixel(x / f, y / f));
        }
        base.close();
        int rx = face.x() * f, ry = face.y() * f, rw = face.w() * f, rh = face.h() * f;
        NativeImage scaled = scaled(photo, rw, rh, true);
        for (int y = 0; y < rh; y++) {
            for (int x = 0; x < rw; x++) out.setPixel(rx + x, ry + y, scaled.getPixel(x, y));
        }
        scaled.close();
        return out;
    }

    /** Area-average resize (also used for mip levels). */
    private static NativeImage scaled(NativeImage src, int w, int h, boolean opaque) {
        NativeImage out = new NativeImage(w, h, false);
        float sx = (float) src.getWidth() / w, sy = (float) src.getHeight() / h;
        for (int y = 0; y < h; y++) {
            int y0 = Math.min(src.getHeight() - 1, (int) (y * sy));
            int y1 = Math.min(src.getHeight(), Math.max(y0 + 1, (int) ((y + 1) * sy)));
            for (int x = 0; x < w; x++) {
                int x0 = Math.min(src.getWidth() - 1, (int) (x * sx));
                int x1 = Math.min(src.getWidth(), Math.max(x0 + 1, (int) ((x + 1) * sx)));
                long a = 0, r = 0, g = 0, b = 0;
                int n = 0;
                for (int yy = y0; yy < y1; yy++) {
                    for (int xx = x0; xx < x1; xx++) {
                        int c = src.getPixel(xx, yy);
                        a += (c >>> 24) & 255;
                        r += (c >> 16) & 255;
                        g += (c >> 8) & 255;
                        b += c & 255;
                        n++;
                    }
                }
                int alpha = opaque ? 255 : (int) (a / n);
                out.setPixel(x, y, (alpha << 24) | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n));
            }
        }
        return out;
    }

    /** Writes the photo (or the original sprite image) into the atlas rectangle of each sprite, for every mip level. */
    private static void patchAtlas(TextureManager tm, Identifier atlasTexture, List<Identifier> sprites,
                                   String resourcePrefix, boolean enable) {
        try {
            AbstractTexture t = tm.getTexture(atlasTexture);
            if (!(t instanceof TextureAtlas atlas)) return;
            GpuTexture gpu = atlas.getTexture();
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            Minecraft mc = Minecraft.getInstance();
            for (Identifier id : sprites) {
                TextureAtlasSprite sprite = atlas.getSprite(id);
                if (sprite == null || sprite == atlas.missingSprite()) continue;
                SpriteContents c = sprite.contents();
                NativeImage source;
                if (enable) {
                    source = photo;
                } else {
                    Identifier res = Identifier.fromNamespaceAndPath(id.getNamespace(), resourcePrefix + id.getPath() + ".png");
                    try (InputStream in = mc.getResourceManager().getResourceOrThrow(res).open()) {
                        source = NativeImage.read(in);
                    }
                }
                for (int m = 0; m < gpu.getMipLevels(); m++) {
                    int w = c.width() >> m, h = c.height() >> m;
                    if (w < 1 || h < 1) break;
                    NativeImage level = scaled(source, w, h, enable);
                    encoder.writeToTexture(gpu, level, m, 0, sprite.getX() >> m, sprite.getY() >> m, w, h, 0, 0);
                    level.close();
                }
                if (!enable) source.close();
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------- GUI panels

    /** The container texture upscaled 4x: the light-grey panel is the photo, the slot interiors are the same photo darkened. */
    private static NativeImage panelTexture(Minecraft mc, Identifier id, Panel panel) throws Exception {
        NativeImage base;
        try (InputStream in = mc.getResourceManager().getResourceOrThrow(id).open()) {
            base = NativeImage.read(in);
        }
        int f = 4;
        NativeImage out = new NativeImage(base.getWidth() * f, base.getHeight() * f, false);
        NativeImage region = scaled(photo, panel.w() * f, panel.h() * f, true);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int c = base.getPixel(x / f, y / f);
                boolean inside = x < panel.w() * f && y < panel.h() * f;
                int rgb = c & 0xFFFFFF;
                if (inside && rgb == 0xC6C6C6) {
                    out.setPixel(x, y, region.getPixel(x, y));
                } else if (inside && rgb == 0x8B8B8B) {
                    // slot interior: the same photo, darkened
                    int p = region.getPixel(x, y);
                    int r = ((p >> 16) & 255) * 11 / 20, g = ((p >> 8) & 255) * 11 / 20, b = (p & 255) * 11 / 20;
                    out.setPixel(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
                } else {
                    out.setPixel(x, y, c);
                }
            }
        }
        base.close();
        region.close();
        return out;
    }

    // ------------------------------------------------------------- face overlay for survivors

    /** A mostly transparent skin: only the face is the photo. Drawn over the player's own skin by the survivor renderer. */
    public static final Identifier FACE_ID = Identifier.parse("manik:daniel_face_overlay");
    private static boolean faceBuilt;

    public static boolean faceReady() { return isOn() && faceBuilt; }

    private static void buildFace(TextureManager tm) {
        NativeImage out = new NativeImage(2048, 2048, false);
        for (int y = 0; y < 2048; y++) {
            for (int x = 0; x < 2048; x++) out.setPixel(x, y, 0);
        }
        NativeImage face = scaled(photo, 256, 256, true);
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) out.setPixel(256 + x, 256 + y, face.getPixel(x, y));
        }
        face.close();
        tm.register(FACE_ID, new DynamicTexture(() -> "manik daniel face", out));
        faceBuilt = true;
    }

    private DanielClient() {}
}

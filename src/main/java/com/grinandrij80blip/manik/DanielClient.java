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

    private static final java.util.Map<Identifier, Identifier> SKINS = new java.util.HashMap<>();
    private static final java.util.Map<Identifier, long[]> SKIN_TRIES = new java.util.HashMap<>();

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
            SKINS.clear();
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
        for (Identifier skin : SKINS.values()) tm.release(skin);
        SKINS.clear();
        SKIN_TRIES.clear();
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

    /** The container texture upscaled 4x, with every light-grey panel pixel replaced by the photo (slots stay). */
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
                boolean grey = (c & 0xFFFFFF) == 0xC6C6C6 && x < panel.w() * f && y < panel.h() * f;
                out.setPixel(x, y, grey ? region.getPixel(x, y) : c);
            }
        }
        base.close();
        region.close();
        return out;
    }

    // ------------------------------------------------------------- player skins

    /** The player's own skin with the photo over the face, built once per skin; the plain skin until it can be read. */
    public static Identifier skinFor(Identifier skinId) {
        if (!isOn() || skinId == null) return skinId;
        Identifier done = SKINS.get(skinId);
        if (done != null) return done;
        long now = System.currentTimeMillis();
        long[] tries = SKIN_TRIES.computeIfAbsent(skinId, k -> new long[]{0, 0});
        if (now - tries[0] < 1500) return skinId;
        tries[0] = now;
        tries[1]++;
        Minecraft mc = Minecraft.getInstance();
        try {
            NativeImage base = readPixels(mc, skinId);
            if (base == null && tries[1] >= 3) {
                try (InputStream in = mc.getResourceManager().getResourceOrThrow(
                        Identifier.parse("minecraft:textures/entity/player/wide/steve.png")).open()) {
                    base = NativeImage.read(in);
                }
            }
            if (base == null) return skinId;
            int bw = base.getWidth(), bh = base.getHeight();
            int f = Math.max(1, 1024 / bw);
            int u = Math.max(1, bw / 64);
            NativeImage out = new NativeImage(bw * f, bh * f, false);
            for (int y = 0; y < out.getHeight(); y++) {
                for (int x = 0; x < out.getWidth(); x++) out.setPixel(x, y, base.getPixel(x / f, y / f));
            }
            base.close();
            int rx = 8 * u * f, ry = 8 * u * f, rs = 8 * u * f;
            NativeImage face = scaled(photo, rs, rs, true);
            for (int y = 0; y < rs; y++) {
                for (int x = 0; x < rs; x++) out.setPixel(rx + x, ry + y, face.getPixel(x, y));
            }
            face.close();
            // the hair layer over the face would hide the photo
            int hx = 40 * u * f, hy = 8 * u * f;
            for (int y = 0; y < rs; y++) {
                for (int x = 0; x < rs; x++) out.setPixel(hx + x, hy + y, 0);
            }
            Identifier nid = Identifier.fromNamespaceAndPath("manik", "daniel_skin/" + Integer.toHexString(skinId.hashCode()));
            mc.getTextureManager().register(nid, new DynamicTexture(() -> "manik daniel skin", out));
            SKINS.put(skinId, nid);
            return nid;
        } catch (Throwable e) {
            return skinId;
        }
    }

    /** Pixels of a skin texture: from a dynamic texture if the skin was downloaded, else from the resources. */
    private static NativeImage readPixels(Minecraft mc, Identifier id) {
        try {
            AbstractTexture t = mc.getTextureManager().getTexture(id);
            if (t instanceof DynamicTexture d && d.getPixels() != null) {
                NativeImage src = d.getPixels();
                NativeImage copy = new NativeImage(src.getWidth(), src.getHeight(), false);
                copy.copyFrom(src);
                return copy;
            }
        } catch (Throwable ignored) {
        }
        try (InputStream in = mc.getResourceManager().getResourceOrThrow(id).open()) {
            return NativeImage.read(in);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private DanielClient() {}
}

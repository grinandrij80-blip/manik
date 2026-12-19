package com.grinandrij80blip.manik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** NPC settings menu opened by an admin in creative mode: name, skin nickname, pose and lines of speech. */
public final class NpcEditScreen extends Screen {
    private static final List<String> POSES = List.of("stand", "sit", "lie");
    private static final List<String> POSE_NAMES = List.of("Стоїть", "Сидить", "Лежить");

    private final String id;
    private final String name0, skin0, lines0;
    private int pose;
    private final float height0;
    private EditBox name, skin, lines, heightBox;
    private Button poseButton;

    private NpcEditScreen(String id, String name, String skin, String pose, float height, String lines) {
        super(Component.literal("NPC"));
        this.id = id;
        this.name0 = name;
        this.skin0 = skin;
        this.lines0 = lines;
        this.pose = Math.max(0, POSES.indexOf(pose));
        this.height0 = height;
    }

    public static void open(String id, String name, String skin, String pose, float height, String lines) {
        Minecraft.getInstance().setScreen(new NpcEditScreen(id, name, skin, pose, height, lines));
    }

    @Override
    protected void init() {
        int w = Math.min(320, this.width - 20);
        int x = (this.width - w) / 2;
        int y = this.height / 2 - 84;
        name = new EditBox(this.font, x, y + 14, w, 20, Component.literal("Ім'я"));
        name.setMaxLength(60);
        name.setValue(name0);
        skin = new EditBox(this.font, x, y + 52, w, 20, Component.literal("Скін"));
        skin.setMaxLength(16);
        skin.setValue(skin0);
        lines = new EditBox(this.font, x, y + 90, w, 20, Component.literal("Репліки"));
        lines.setMaxLength(1500);
        lines.setValue(lines0);
        heightBox = new EditBox(this.font, x + w - 60, y + 128, 60, 20, Component.literal("Висота"));
        heightBox.setMaxLength(5);
        heightBox.setValue(String.valueOf(height0));
        this.addRenderableWidget(name);
        this.addRenderableWidget(skin);
        this.addRenderableWidget(lines);
        this.addRenderableWidget(heightBox);
        poseButton = Button.builder(poseLabel(), b -> {
            pose = (pose + 1) % POSES.size();
            b.setMessage(poseLabel());
        }).bounds(x, y + 128, w - 70, 20).build();
        this.addRenderableWidget(poseButton);
        this.addRenderableWidget(Button.builder(Component.literal("Зберегти"), b -> save())
                .bounds(x, y + 158, w / 2 - 3, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Скасувати"), b -> onClose())
                .bounds(x + w / 2 + 3, y + 158, w / 2 - 3, 20).build());
    }

    private Component poseLabel() {
        return Component.literal("Поза: " + POSE_NAMES.get(pose));
    }

    private void save() {
        float h = height0;
        try {
            h = Float.parseFloat(heightBox.getValue().replace(',', '.'));
        } catch (NumberFormatException ignored) {
        }
        ManikNetwork.sendNpcEditSave(id, name.getValue(), skin.getValue(), POSES.get(pose), h, lines.getValue());
        onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, this.width, this.height, 0xB0000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int w = Math.min(320, this.width - 20);
        int x = (this.width - w) / 2;
        int y = this.height / 2 - 84;
        g.drawString(this.font, "Налаштування NPC: " + id, x, y - 8, 0xFFFFD27A, true);
        g.drawString(this.font, "Ім'я над головою", x, y + 4, 0xFFAAAAAA, true);
        g.drawString(this.font, "Скін (нік гравця)", x, y + 42, 0xFFAAAAAA, true);
        g.drawString(this.font, "Репліки (розділяй знаком |)", x, y + 80, 0xFFAAAAAA, true);
        g.drawString(this.font, "Висота сидіння", x + w - 60, y + 118, 0xFFAAAAAA, true);
    }
}

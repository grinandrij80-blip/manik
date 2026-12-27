package com.grinandrij80blip.manik;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public final class ManikNetwork {
    private record UseInputPacket(boolean held) {}
    private record StaminaSyncPacket(int stamina, int exhaustionTicks, int jumpBlockedTicks,
                                     boolean active, boolean canSprint) {}

    private record ExitSyncPacket(int phase, int ticksLeft) {}
    private record ShakePacket(int ticks) {}
    private record NightPacket(int level) {}
    private record QuestSyncPacket(java.util.List<QuestView> quests) {}
    private record QuestToastPacket(int kind, String title) {}
    private record QuestOpenRequestPacket() {}
    private record QuestOpenPacket() {}
    private record DanielPhotoPacket(int index, int total, byte[] data) {}
    private record DanielStatePacket(boolean on) {}
    private record NpcEditPacket(String id, String name, String skin, String pose, float height, String lines) {}
    private record NpcSavePacket(String id, String name, String skin, String pose, float height, String lines) {}
    private record CarryPacket(boolean carrying) {}
    private record CarrierPacket(int entityId) {}
    private record JumpscarePacket(int kind) {}
    public static final int CINEMATIC_START = 0;
    public static final int CINEMATIC_FADE_IN = 1;
    public static final int CINEMATIC_WIN = 2;
    public static final int CINEMATIC_CANCEL = 3;
    public static final int CINEMATIC_MENU = 4;
    public static final int CINEMATIC_MENU_CLOSE = 5;
    private record ManiacChoicePacket(int type) {}
    private record WheelPacket(int result) {}
    private record GrabPacket(boolean grabbed) {}
    private record HandEscapePacket() {}
    private record BlowOpenPacket() {}
    private record BlowDonePacket() {}
    private record CinematicPacket(int type, int value) {}

    private record PowerRequestPacket(int slot) {}
    private record PowerSyncPacket(int cooldown1, int active1, int cooldown2, int active2, boolean enabled, int type) {}

    private static final SimpleChannel CHANNEL =
            ChannelBuilder.named("manik:main").networkProtocolVersion(19).simpleChannel();

    private static final StreamCodec<RegistryFriendlyByteBuf, UseInputPacket> USE_INPUT_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeBoolean(packet.held()),
                    buffer -> new UseInputPacket(buffer.readBoolean())
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, StaminaSyncPacket> STAMINA_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> {
                        buffer.writeVarInt(packet.stamina());
                        buffer.writeVarInt(packet.exhaustionTicks());
                        buffer.writeVarInt(packet.jumpBlockedTicks());
                        buffer.writeBoolean(packet.active());
                        buffer.writeBoolean(packet.canSprint());
                    },
                    buffer -> new StaminaSyncPacket(
                            buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                            buffer.readBoolean(), buffer.readBoolean())
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, CinematicPacket> CINEMATIC_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> {
                        buffer.writeVarInt(packet.type());
                        buffer.writeVarInt(packet.value());
                    },
                    buffer -> new CinematicPacket(buffer.readVarInt(), buffer.readVarInt()));

    private static final StreamCodec<RegistryFriendlyByteBuf, PowerRequestPacket> POWER_REQUEST_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.slot()),
                    buffer -> new PowerRequestPacket(buffer.readVarInt()));

    private static final StreamCodec<RegistryFriendlyByteBuf, JumpscarePacket> JUMPSCARE_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.kind()),
                    buffer -> new JumpscarePacket(buffer.readVarInt()));

    private static final StreamCodec<RegistryFriendlyByteBuf, GrabPacket> GRAB_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeBoolean(packet.grabbed()),
                    buffer -> new GrabPacket(buffer.readBoolean()));

    private static final StreamCodec<RegistryFriendlyByteBuf, HandEscapePacket> ESCAPE_CODEC =
            StreamCodec.of((buffer, packet) -> {}, buffer -> new HandEscapePacket());

    private static final StreamCodec<RegistryFriendlyByteBuf, WheelPacket> WHEEL_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.result()),
                    buffer -> new WheelPacket(buffer.readVarInt()));

    private static final StreamCodec<RegistryFriendlyByteBuf, ManiacChoicePacket> CHOICE_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.type()),
                    buffer -> new ManiacChoicePacket(buffer.readVarInt()));

    private static final StreamCodec<RegistryFriendlyByteBuf, PowerSyncPacket> POWER_SYNC_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> {
                        buffer.writeVarInt(packet.cooldown1());
                        buffer.writeVarInt(packet.active1());
                        buffer.writeVarInt(packet.cooldown2());
                        buffer.writeVarInt(packet.active2());
                        buffer.writeBoolean(packet.enabled());
                        buffer.writeVarInt(packet.type());
                    },
                    buffer -> new PowerSyncPacket(buffer.readVarInt(), buffer.readVarInt(),
                            buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(), buffer.readVarInt())
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, ExitSyncPacket> EXIT_SYNC_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> {
                        buffer.writeVarInt(packet.phase());
                        buffer.writeVarInt(packet.ticksLeft());
                    },
                    buffer -> new ExitSyncPacket(buffer.readVarInt(), buffer.readVarInt())
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, ShakePacket> SHAKE_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.ticks()),
                    buffer -> new ShakePacket(buffer.readVarInt())
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, CarryPacket> CARRY_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeBoolean(packet.carrying()),
                    buffer -> new CarryPacket(buffer.readBoolean())
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, CarrierPacket> CARRIER_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.entityId() + 1),
                    buffer -> new CarrierPacket(buffer.readVarInt() - 1)
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, BlowOpenPacket> BLOW_OPEN_CODEC =
            StreamCodec.of((buffer, packet) -> {}, buffer -> new BlowOpenPacket());
    private static final StreamCodec<RegistryFriendlyByteBuf, BlowDonePacket> BLOW_DONE_CODEC =
            StreamCodec.of((buffer, packet) -> {}, buffer -> new BlowDonePacket());

    private static final StreamCodec<RegistryFriendlyByteBuf, NightPacket> NIGHT_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> buffer.writeVarInt(packet.level()),
                    buffer -> new NightPacket(buffer.readVarInt()));

    private static final StreamCodec<RegistryFriendlyByteBuf, QuestSyncPacket> QUEST_SYNC_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> QuestView.writeAll(buffer, packet.quests()),
                    buffer -> new QuestSyncPacket(QuestView.readAll(buffer)));
    private static final StreamCodec<RegistryFriendlyByteBuf, QuestToastPacket> QUEST_TOAST_CODEC =
            StreamCodec.of(
                    (buffer, packet) -> { buffer.writeVarInt(packet.kind()); buffer.writeUtf(packet.title(), 256); },
                    buffer -> new QuestToastPacket(buffer.readVarInt(), buffer.readUtf(256)));
    private static final StreamCodec<RegistryFriendlyByteBuf, QuestOpenRequestPacket> QUEST_REQ_CODEC =
            StreamCodec.of((buffer, packet) -> {}, buffer -> new QuestOpenRequestPacket());
    private static final StreamCodec<RegistryFriendlyByteBuf, QuestOpenPacket> QUEST_OPEN_CODEC =
            StreamCodec.of((buffer, packet) -> {}, buffer -> new QuestOpenPacket());

    private static final StreamCodec<RegistryFriendlyByteBuf, NpcEditPacket> NPC_EDIT_CODEC =
            StreamCodec.of(
                    (b, p) -> { b.writeUtf(p.id(), 64); b.writeUtf(p.name(), 128); b.writeUtf(p.skin(), 32);
                        b.writeUtf(p.pose(), 16); b.writeFloat(p.height()); b.writeUtf(p.lines(), 2000); },
                    b -> new NpcEditPacket(b.readUtf(64), b.readUtf(128), b.readUtf(32), b.readUtf(16),
                            b.readFloat(), b.readUtf(2000)));

    private static final StreamCodec<RegistryFriendlyByteBuf, NpcSavePacket> NPC_SAVE_CODEC =
            StreamCodec.of(
                    (b, p) -> { b.writeUtf(p.id(), 64); b.writeUtf(p.name(), 128); b.writeUtf(p.skin(), 32);
                        b.writeUtf(p.pose(), 16); b.writeFloat(p.height()); b.writeUtf(p.lines(), 2000); },
                    b -> new NpcSavePacket(b.readUtf(64), b.readUtf(128), b.readUtf(32), b.readUtf(16),
                            b.readFloat(), b.readUtf(2000)));

    private static final StreamCodec<RegistryFriendlyByteBuf, DanielPhotoPacket> DANIEL_PHOTO_CODEC =
            StreamCodec.of(
                    (b, p) -> { b.writeVarInt(p.index()); b.writeVarInt(p.total()); b.writeByteArray(p.data()); },
                    b -> new DanielPhotoPacket(b.readVarInt(), b.readVarInt(), b.readByteArray(60000)));
    private static final StreamCodec<RegistryFriendlyByteBuf, DanielStatePacket> DANIEL_STATE_CODEC =
            StreamCodec.of((b, p) -> b.writeBoolean(p.on()), b -> new DanielStatePacket(b.readBoolean()));

    public static void register() {
        CHANNEL.play().flow(PacketFlow.SERVERBOUND)
                .addMain(UseInputPacket.class, USE_INPUT_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) GeneratorManager.setUseInputHeld(sender, packet.held());
                })
                .addMain(QuestOpenRequestPacket.class, QUEST_REQ_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) QuestManager.onOpenRequest(sender);
                })
                .addMain(NpcSavePacket.class, NPC_SAVE_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) NpcManager.onEditSave(sender, packet.id(), packet.name(), packet.skin(),
                            packet.pose(), packet.height(), packet.lines());
                })
                .addMain(BlowDonePacket.class, BLOW_DONE_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) ExtraManiacs.onBlowDone(sender);
                })
                .addMain(HandEscapePacket.class, ESCAPE_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) HandTrapManager.onEscape(sender);
                })
                .addMain(ManiacChoicePacket.class, CHOICE_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) ManiacSelection.choose(sender, packet.type());
                })
                .addMain(PowerRequestPacket.class, POWER_REQUEST_CODEC, (packet, context) -> {
                    ServerPlayer sender = context.getSender();
                    if (sender != null) PowerManager.activate(sender, packet.slot());
                });

        CHANNEL.play().flow(PacketFlow.CLIENTBOUND)
                .addMain(StaminaSyncPacket.class, STAMINA_CODEC,
                        (packet, context) -> StaminaHud.update(
                                packet.stamina(), packet.exhaustionTicks(),
                                packet.jumpBlockedTicks(), packet.active(), packet.canSprint()))
                .addMain(ExitSyncPacket.class, EXIT_SYNC_CODEC,
                        (packet, context) -> ExitHud.update(packet.phase(), packet.ticksLeft()))
                .addMain(QuestSyncPacket.class, QUEST_SYNC_CODEC,
                        (packet, context) -> QuestClient.setQuests(packet.quests()))
                .addMain(QuestToastPacket.class, QUEST_TOAST_CODEC,
                        (packet, context) -> QuestClient.toast(packet.kind(), packet.title()))
                .addMain(QuestOpenPacket.class, QUEST_OPEN_CODEC,
                        (packet, context) -> QuestClient.open())
                .addMain(NpcEditPacket.class, NPC_EDIT_CODEC,
                        (packet, context) -> NpcEditScreen.open(packet.id(), packet.name(), packet.skin(),
                                packet.pose(), packet.height(), packet.lines()))
                .addMain(DanielPhotoPacket.class, DANIEL_PHOTO_CODEC,
                        (packet, context) -> DanielClient.onChunk(packet.index(), packet.total(), packet.data()))
                .addMain(DanielStatePacket.class, DANIEL_STATE_CODEC,
                        (packet, context) -> DanielClient.onState(packet.on()))
                .addMain(NightPacket.class, NIGHT_CODEC,
                        (packet, context) -> NightClient.setLevel(packet.level()))
                .addMain(ShakePacket.class, SHAKE_CODEC,
                        (packet, context) -> ShakeClient.start(packet.ticks()))
                .addMain(PowerSyncPacket.class, POWER_SYNC_CODEC,
                        (packet, context) -> PowerHud.update(
                                packet.cooldown1(), packet.active1(),
                                packet.cooldown2(), packet.active2(), packet.enabled(), packet.type()))
                .addMain(CarryPacket.class, CARRY_CODEC,
                        (packet, context) -> CarryState.set(packet.carrying()))
                .addMain(CarrierPacket.class, CARRIER_CODEC,
                        (packet, context) -> CarryState.setCarrierId(packet.entityId()))
                .addMain(CinematicPacket.class, CINEMATIC_CODEC,
                        (packet, context) -> CinematicHud.handle(packet.type(), packet.value()))
                .addMain(BlowOpenPacket.class, BLOW_OPEN_CODEC,
                        (packet, context) -> BlowScreen.open())
                .addMain(GrabPacket.class, GRAB_CODEC,
                        (packet, context) -> HandTrapClient.setGrabbed(packet.grabbed()))
                .addMain(WheelPacket.class, WHEEL_CODEC,
                        (packet, context) -> WheelHud.start(packet.result()))
                .addMain(JumpscarePacket.class, JUMPSCARE_CODEC,
                        (packet, context) -> JumpscareHud.start(packet.kind()))
                .build();
    }

    public static void sendUseInput(boolean held) {
        CHANNEL.send(new UseInputPacket(held), PacketDistributor.SERVER.noArg());
    }

    public static void sendExit(ServerPlayer player, int phase, int ticksLeft) {
        CHANNEL.send(new ExitSyncPacket(phase, ticksLeft), PacketDistributor.PLAYER.with(player));
    }

    public static void sendQuestSync(ServerPlayer player, java.util.List<QuestView> quests) {
        CHANNEL.send(new QuestSyncPacket(quests), PacketDistributor.PLAYER.with(player));
    }

    public static void sendQuestToast(ServerPlayer player, int kind, String title) {
        CHANNEL.send(new QuestToastPacket(kind, title), PacketDistributor.PLAYER.with(player));
    }

    public static void sendQuestOpen(ServerPlayer player) {
        CHANNEL.send(new QuestOpenPacket(), PacketDistributor.PLAYER.with(player));
    }

    public static void sendNpcEdit(ServerPlayer player, String id, String name, String skin, String pose, float height, String lines) {
        CHANNEL.send(new NpcEditPacket(id, name, skin, pose, height, lines), PacketDistributor.PLAYER.with(player));
    }

    public static void sendNpcEditSave(String id, String name, String skin, String pose, float height, String lines) {
        CHANNEL.send(new NpcSavePacket(id, name, skin, pose, height, lines), PacketDistributor.SERVER.noArg());
    }

    public static void sendDanielPhoto(ServerPlayer player, int index, int total, byte[] data) {
        CHANNEL.send(new DanielPhotoPacket(index, total, data), PacketDistributor.PLAYER.with(player));
    }

    public static void sendDanielState(ServerPlayer player, boolean on) {
        CHANNEL.send(new DanielStatePacket(on), PacketDistributor.PLAYER.with(player));
    }

    public static void sendQuestOpenRequest() {
        CHANNEL.send(new QuestOpenRequestPacket(), PacketDistributor.SERVER.noArg());
    }

    public static void sendNight(ServerPlayer player, int level) {
        CHANNEL.send(new NightPacket(level), PacketDistributor.PLAYER.with(player));
    }

    public static void sendShake(ServerPlayer player, int ticks) {
        CHANNEL.send(new ShakePacket(ticks), PacketDistributor.PLAYER.with(player));
    }

    public static void sendPowerRequest(int slot) {
        CHANNEL.send(new PowerRequestPacket(slot), PacketDistributor.SERVER.noArg());
    }

    public static void sendManiacChoice(int type) {
        CHANNEL.send(new ManiacChoicePacket(type), PacketDistributor.SERVER.noArg());
    }

    public static void sendPower(ServerPlayer player, int cooldown1, int active1,
                                 int cooldown2, int active2, boolean enabled, int type) {
        CHANNEL.send(new PowerSyncPacket(cooldown1, active1, cooldown2, active2, enabled, type),
                PacketDistributor.PLAYER.with(player));
    }

    public static void sendCarry(ServerPlayer player, boolean carrying) {
        CHANNEL.send(new CarryPacket(carrying), PacketDistributor.PLAYER.with(player));
    }

    public static void sendCarrier(ServerPlayer player, int entityId) {
        CHANNEL.send(new CarrierPacket(entityId), PacketDistributor.PLAYER.with(player));
    }

    public static void sendCinematic(ServerPlayer player, int type, int value) {
        CHANNEL.send(new CinematicPacket(type, value), PacketDistributor.PLAYER.with(player));
    }

    public static void sendGrab(ServerPlayer player, boolean grabbed) {
        CHANNEL.send(new GrabPacket(grabbed), PacketDistributor.PLAYER.with(player));
    }

    public static void sendBlowOpen(ServerPlayer player) {
        CHANNEL.send(new BlowOpenPacket(), PacketDistributor.PLAYER.with(player));
    }

    public static void sendBlowDone() {
        CHANNEL.send(new BlowDonePacket(), PacketDistributor.SERVER.noArg());
    }

    public static void sendHandEscape() {
        CHANNEL.send(new HandEscapePacket(), PacketDistributor.SERVER.noArg());
    }

    public static void sendWheel(ServerPlayer player, int result) {
        CHANNEL.send(new WheelPacket(result), PacketDistributor.PLAYER.with(player));
    }

    public static void sendJumpscare(ServerPlayer player, int kind) {
        CHANNEL.send(new JumpscarePacket(kind), PacketDistributor.PLAYER.with(player));
    }

    public static void sendStamina(ServerPlayer player, int stamina, int exhaustionTicks,
                                   int jumpBlockedTicks, boolean active, boolean canSprint) {
        CHANNEL.send(new StaminaSyncPacket(
                        stamina, exhaustionTicks, jumpBlockedTicks, active, canSprint),
                PacketDistributor.PLAYER.with(player));
    }

    private ManikNetwork() {}
}

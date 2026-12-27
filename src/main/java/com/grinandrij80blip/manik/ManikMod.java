package com.grinandrij80blip.manik;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

@Mod(ManikMod.MOD_ID)
public final class ManikMod {
    public static final String MOD_ID = "manik";
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final RegistryObject<CreativeModeTab> MANIK_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .title(Component.translatable("itemGroup.manik.main"))
                    .icon(() -> new ItemStack(ManikItems.MARK_GLOVE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ManikBlocks.ITEM_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.GENERATOR_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.GENERATOR_ITEM.get());
                        output.accept(ManikItems.CANISTER.get());
                        output.accept(ManikBlocks.SURVIVOR_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.KILLER_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.EXIT_DOOR_ITEM.get());
                        output.accept(ManikBlocks.EXIT_DOOR2_ITEM.get());
                        output.accept(ManikBlocks.CRATE_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.LOBBY_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.EXIT_SPAWN_ITEM.get());
                        output.accept(ManikBlocks.ROUND_LEVER_ITEM.get());
                        output.accept(ManikBlocks.TRAP_ITEM.get());
                        output.accept(ManikBlocks.HAND_TRAP_ITEM.get());
                        output.accept(ManikItems.MEDKIT.get());
                        output.accept(ManikItems.ADRENALINE.get());
                        output.accept(ManikItems.MACADAMIA.get());
                        output.accept(ManikItems.CROWBAR.get());
                        output.accept(ManikItems.STUN_GUN.get());
                        output.accept(ManikItems.WRENCH.get());
                        output.accept(ManikItems.FLASHLIGHT.get());
                        output.accept(ManikItems.HEADLAMP.get());
                        output.accept(ManikItems.TRIPWIRE.get());
                        output.accept(ManikItems.MARK_GLOVE.get());
                        output.accept(ManikItems.CLOWN_HAMMER.get());
                        output.accept(ManikItems.SMOKER.get());
                        output.accept(ManikItems.MINI_HIVE.get());
                        output.accept(ManikItems.HONEY_BOTTLE.get());
                        output.accept(ManikItems.FEATHER_BOW.get());
                        output.accept(ManikItems.CANDLE_ITEM.get());
                        output.accept(ManikItems.DAGGER.get());
                    }).build());

    public ManikMod(FMLJavaModLoadingContext context) {
        ManikNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInputHandler.register();
            StaminaHud.register();
            ManiacClient.register();
            DanielClient.register();
            PowerHud.register();
            ExitHud.register();
            ShakeClient.register();
            JumpscareHud.register();
            CarryHud.register();
            CarryRender.register();
            HandItems.register();
            CinematicHud.register();
            WheelHud.register();
            HayHud.register();
            QuestClient.register();
            GeneratorHud.register();
            HandTrapClient.register();
        }
        RegisterCommandsEvent.BUS.addListener(GameCommands::onRegisterCommands);
        net.minecraftforge.event.server.ServerStartingEvent.BUS.addListener(event -> {
            ItemWeight.load(event.getServer());
            ModelStyle.load(event.getServer());
            BlockLock.load(event.getServer());
            Items3D.load(event.getServer());
            NightSettings.load(event.getServer());
            QuestAdmin.load(event.getServer());
            QuestManager.load(event.getServer());
            NpcManager.load(event.getServer());
            DanielManager.load(event.getServer());
        });
        BlockEvent.EntityPlaceEvent.BUS.addListener(SpawnPointManager::onBlockPlace);
        BlockEvent.EntityPlaceEvent.BUS.addListener(
                (java.util.function.Predicate<BlockEvent.EntityPlaceEvent>) TrapManager::onBlockPlace);
        BlockEvent.BreakEvent.BUS.addListener(
                (java.util.function.Predicate<BlockEvent.BreakEvent>) TrapManager::onBlockBreak);
        BlockEvent.BreakEvent.BUS.addListener(
                (java.util.function.Predicate<BlockEvent.BreakEvent>) BlockLock::onBlockBreak);
        BlockEvent.BreakEvent.BUS.addListener(SpawnPointManager::onBlockBreak);
        BlockEvent.EntityPlaceEvent.BUS.addListener(
                (java.util.function.Predicate<BlockEvent.EntityPlaceEvent>) HandTrapManager::onBlockPlace);
        BlockEvent.BreakEvent.BUS.addListener(
                (java.util.function.Predicate<BlockEvent.BreakEvent>) HandTrapManager::onBlockBreak);
        ChunkEvent.Load.BUS.addListener(SpawnPointManager::onChunkLoad);
        net.minecraftforge.event.entity.player.EntityItemPickupEvent.BUS.addListener(
                (java.util.function.Predicate<net.minecraftforge.event.entity.player.EntityItemPickupEvent>) PickupGuard::onPickup);
        PlayerInteractEvent.RightClickBlock.BUS.addListener(GeneratorManager::onRightClickBlock);
        PlayerInteractEvent.RightClickBlock.BUS.addListener(TrapManager::onRightClickBlock);
        AttackEntityEvent.BUS.addListener(GloveManager::onAttackEntity);
        AttackEntityEvent.BUS.addListener(
                (java.util.function.Predicate<AttackEntityEvent>) FrameGuard::onAttack);
        PlayerInteractEvent.EntityInteract.BUS.addListener(
                (java.util.function.Predicate<PlayerInteractEvent.EntityInteract>) FrameGuard::onInteract);
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(
                (java.util.function.Predicate<PlayerInteractEvent.EntityInteractSpecific>) FrameGuard::onInteractSpecific);
        TickEvent.ServerTickEvent.Post.BUS.addListener(QuestManager::onServerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(NpcManager::onServerTick);
        AttackEntityEvent.BUS.addListener(
                (java.util.function.Predicate<AttackEntityEvent>) NpcManager::onAttack);
        PlayerInteractEvent.EntityInteract.BUS.addListener(
                (java.util.function.Predicate<PlayerInteractEvent.EntityInteract>) NpcManager::onInteract);
        PlayerInteractEvent.RightClickBlock.BUS.addListener(QuestManager::onRightClickBlock);
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
                QuestManager.sync(sp);
                DanielManager.onLogin(sp);
            }
        });
        PlayerInteractEvent.RightClickBlock.BUS.addListener(ExtraManiacs::onRightClickBlock);
        BlockEvent.BreakEvent.BUS.addListener(
                (java.util.function.Predicate<BlockEvent.BreakEvent>) ExtraManiacs::onBlockBreak);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(ExtraManiacs::onPlayerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(ExtraManiacs::onServerTick);
        AttackEntityEvent.BUS.addListener(CarryManager::onAttack);
        PlayerInteractEvent.RightClickBlock.BUS.addListener(CarryManager::onRightClickBlock);
        PlayerInteractEvent.RightClickItem.BUS.addListener(
                (java.util.function.Predicate<PlayerInteractEvent.RightClickItem>) CarryManager::onRightClickItem);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(CarryManager::onPlayerTick);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(CarryManager::onLogout);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(TrapManager::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(GeneratorManager::onPlayerTick);
        TickEvent.PlayerTickEvent.Pre.BUS.addListener(StaminaManager::enforceNoSprint);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(StaminaManager::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(ManiacBodyManager::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(SurvivorBodyManager::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(Items3D::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(NightSettings::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(FlashlightManager::onPlayerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(FlashlightManager::onServerTick);
        net.minecraftforge.event.server.ServerStoppingEvent.BUS.addListener(
                event -> FlashlightManager.clearAll(event.getServer()));
        TickEvent.PlayerTickEvent.Post.BUS.addListener(HeartbeatManager::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(SoundsCommand::onPlayerTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(PowerManager::onPlayerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(ExitManager::onServerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(CinematicManager::onServerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(TripwireManager::onServerTick);
        TickEvent.ServerTickEvent.Post.BUS.addListener(ShockManager::onServerTick);
        net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent.BUS.addListener(TripwireManager::onLivingJump);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(PowerManager::onLogout);
        net.minecraftforge.event.entity.living.LivingHurtEvent.BUS.addListener(
                (java.util.function.Predicate<net.minecraftforge.event.entity.living.LivingHurtEvent>) PowerManager::onLivingHurt);
        net.minecraftforge.event.entity.EntityAttributeCreationEvent.BUS.addListener(ManikEntities::onAttributes);
        net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent.BUS.addListener(StaminaManager::onLivingJump);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(GeneratorManager::onPlayerLogout);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(StaminaManager::onLogout);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(GloveManager::onLogout);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(ManiacBodyManager::onLogout);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(SurvivorBodyManager::onLogout);
        var modBusGroup = context.getModBusGroup();
        ManikBlocks.BLOCKS.register(modBusGroup);
        ManikItems.ITEMS.register(modBusGroup);
        ManikEntities.ENTITY_TYPES.register(modBusGroup);
        ManikSounds.SOUNDS.register(modBusGroup);
        CREATIVE_TABS.register(modBusGroup);
    }
}

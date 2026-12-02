package com.grinandrij80blip.manik;

import net.minecraftforge.client.event.EntityRenderersEvent;

/** Client-only registration of the maniac model and its renderer. */
public final class ManiacClient {
    public static void register() {
        EntityRenderersEvent.RegisterLayerDefinitions.BUS.addListener(ManiacClient::onLayers);
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(ManiacClient::onRenderers);
    }

    private static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ManiacBodyModel.LAYER, ManiacBodyModel::createBodyLayer);
        event.registerLayerDefinition(LegacyManiacBodyModel.LAYER, LegacyManiacBodyModel::createBodyLayer);
        event.registerLayerDefinition(LegacyClownBodyModel.LAYER, LegacyClownBodyModel::createBodyLayer);
        event.registerLayerDefinition(LegacyBeekeeperBodyModel.LAYER, LegacyBeekeeperBodyModel::createBodyLayer);
        event.registerLayerDefinition(LegacyAngelBodyModel.LAYER, LegacyAngelBodyModel::createBodyLayer);
        event.registerLayerDefinition(ClownBodyModel.LAYER, ClownBodyModel::createBodyLayer);
        event.registerLayerDefinition(BeekeeperBodyModel.LAYER, BeekeeperBodyModel::createBodyLayer);
        event.registerLayerDefinition(AngelBodyModel.LAYER, AngelBodyModel::createBodyLayer);
        event.registerLayerDefinition(SurvivorBodyModel.LAYER, () -> SurvivorBodyModel.createBodyLayer(false));
        event.registerLayerDefinition(SurvivorBodyModel.LAYER_SLIM, () -> SurvivorBodyModel.createBodyLayer(true));
        event.registerLayerDefinition(HelicopterModel.LAYER, HelicopterModel::createBodyLayer);
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ManikEntities.MANIAC_BODY.get(), ctx -> new ExtraBodyRenderer(ctx,
                new ManiacBodyModel(ctx.bakeLayer(ManiacBodyModel.LAYER)), "maniac_body", 0.9F, 0.25F)
                .withLegacy(ctx, new LegacyManiacBodyModel(ctx.bakeLayer(LegacyManiacBodyModel.LAYER)), "maniac_body_legacy", 0.9F));
        event.registerEntityRenderer(ManikEntities.CLOWN_BODY.get(), ctx -> new ExtraBodyRenderer(ctx, new ClownBodyModel(ctx.bakeLayer(ClownBodyModel.LAYER)), "clown_body", 0.9F, 0.25F)
                .withLegacy(ctx, new LegacyClownBodyModel(ctx.bakeLayer(LegacyClownBodyModel.LAYER)), "clown_body_legacy", 0.9F));
        event.registerEntityRenderer(ManikEntities.BEEKEEPER_BODY.get(), ctx -> new ExtraBodyRenderer(ctx,
                new BeekeeperBodyModel(ctx.bakeLayer(BeekeeperBodyModel.LAYER)), "beekeeper_body", 1.0F, 0.25F)
                .withLegacy(ctx, new LegacyBeekeeperBodyModel(ctx.bakeLayer(LegacyBeekeeperBodyModel.LAYER)), "beekeeper_body_legacy", 1.0F));
        event.registerEntityRenderer(ManikEntities.ANGEL_BODY.get(), ctx -> new ExtraBodyRenderer(ctx,
                new AngelBodyModel(ctx.bakeLayer(AngelBodyModel.LAYER)), "angel_body", 0.4F, 0.25F)
                .withLegacy(ctx, new LegacyAngelBodyModel(ctx.bakeLayer(LegacyAngelBodyModel.LAYER)), "angel_body_legacy", 0.4F));
        event.registerEntityRenderer(ManikEntities.SURVIVOR_BODY.get(), ctx -> new SurvivorBodyRenderer(ctx,
                new SurvivorBodyModel(ctx.bakeLayer(SurvivorBodyModel.LAYER)))
                .withSlim(ctx, new SurvivorBodyModel(ctx.bakeLayer(SurvivorBodyModel.LAYER_SLIM))));
        event.registerEntityRenderer(ManikEntities.MINION_BODY.get(), ctx -> new SurvivorBodyRenderer(ctx,
                new SurvivorBodyModel(ctx.bakeLayer(SurvivorBodyModel.LAYER))).asMinion());
        event.registerEntityRenderer(ManikEntities.HAY_PROJECTILE.get(),
                net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ManikEntities.HELICOPTER.get(), HelicopterRenderer::new);
    }

    private ManiacClient() {}
}

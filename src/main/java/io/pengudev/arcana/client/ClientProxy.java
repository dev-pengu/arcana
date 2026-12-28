package io.pengudev.arcana.client;

import io.pengudev.arcana.client.gui.AspectListTooltip;
import io.pengudev.arcana.client.gui.GogglesOverlay;
import io.pengudev.arcana.client.gui.ScannerOverlay;
import io.pengudev.arcana.client.gui.WandHudOverlay;
import io.pengudev.arcana.client.gui.arcanum.CostTooltip;
import io.pengudev.arcana.client.gui.arcanum.PrerequisiteTooltip;
import io.pengudev.arcana.client.gui.arcanum.page.PageLayouts;
import io.pengudev.arcana.client.gui.arcanum.page.RecipeDisplays;
import io.pengudev.arcana.client.model.ArcanumModel;
import io.pengudev.arcana.client.model.CastingDeviceModel;
import io.pengudev.arcana.client.render.ArcanumItemRenderer;
import io.pengudev.arcana.client.render.NodeTextures;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.item.CrystalItem;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaRecipes;
import io.pengudev.arcana.integration.ModIntegration;

import net.minecraft.client.RecipeBookCategories;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class ClientProxy {

    public ClientProxy(IEventBus eventBus) {
        eventBus.register(this);
        ModIntegration.addEnabledListeners(eventBus, FMLClientSetupEvent.class);
    }

    @SubscribeEvent
    public void clientSetup(FMLClientSetupEvent e) {
        ClientPacketHandler.checkHandlers();
        e.enqueueWork(() -> ItemProperties.register(ArcanaItems.ARCANUM.get(), ArcanumItem.OPEN_PROPERTY,
                (stack, level, entity, seed) -> ArcanumItem.isOpen(stack) ? 1 : 0));
        e.enqueueWork(() -> ItemProperties.register(ArcanaItems.SCANNER.get(), ScannerItem.SCANNING_PROPERTY,
                (stack, level, entity, seed) -> ScannerItem.isScanning(stack, entity) ? 1 : 0));
        e.enqueueWork(() -> ItemProperties.register(ArcanaItems.ASPECT_CRYSTAL.get(), CrystalItem.TEXTURE_PROPERTY,
                (stack, level, entity, seed) -> CrystalItem.textureNumber(stack)));
        e.enqueueWork(() -> ItemProperties.register(ArcanaItems.PHIAL.get(), PhialItem.AMOUNT_PROPERTY,
                (stack, level, entity, seed) -> PhialItem.shownAmount(stack)));
        e.enqueueWork(() -> Sheets.addWoodType(ArcanaBlocks.GREATWOOD_TYPE));
        e.enqueueWork(() -> {
            RecipeDisplays.postRegisterEvent();
            PageLayouts.postRegisterEvent();
        });
    }

    @SubscribeEvent
    public void registerRecipeBookCategories(RegisterRecipeBookCategoriesEvent e) {
        e.registerRecipeCategoryFinder(ArcanaRecipes.ARCANE_CRAFTING.get(), recipe -> RecipeBookCategories.UNKNOWN);
        e.registerRecipeCategoryFinder(ArcanaRecipes.ALCHEMY.get(), recipe -> RecipeBookCategories.UNKNOWN);
    }

    @SubscribeEvent
    public void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders e) {
        e.register("casting_device", CastingDeviceModel.Loader.INSTANCE);
    }

    @SubscribeEvent
    public void registerOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), ScannerOverlay.ID, ScannerOverlay::render);
        e.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), GogglesOverlay.ID, GogglesOverlay::render);
        e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), WandHudOverlay.ID, WandHudOverlay::render);
    }

    @SubscribeEvent
    public void registerBlockColors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> level != null && pos != null ?
                BiomeColors.getAverageWaterColor(level, pos) : -1, ArcanaBlocks.CRUCIBLE.get());
    }

    @SubscribeEvent
    public void registerItemColors(RegisterColorHandlersEvent.Item e) {
        e.register((stack, layer) -> layer == 0 ? EssenceItem.color(stack) : -1, ArcanaItems.ESSENCE.get());
        e.register(CrystalItem::color, ArcanaItems.ASPECT_CRYSTAL.get());
        e.register(PhialItem::color, ArcanaItems.PHIAL.get());
    }

    @SubscribeEvent
    public void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(ArcanumModel.LAYER, ArcanumModel::createLayer);
    }

    @SubscribeEvent
    public void registerTooltips(RegisterClientTooltipComponentFactoriesEvent e) {
        e.register(PrerequisiteTooltip.class, PrerequisiteTooltip.Client::new);
        e.register(CostTooltip.class, CostTooltip.Client::new);
        e.register(AspectListTooltip.class, AspectListTooltip.Client::new);
    }

    @SubscribeEvent
    public void registerReloadListeners(RegisterClientReloadListenersEvent e) {
        // Only drops the baked model, so it is safe to register before the game's renderers exist.
        e.registerReloadListener((barrier, manager, prepProfiler, applyProfiler, prepExecutor, applyExecutor) -> barrier
                .wait(null).thenRunAsync(ArcanumItemRenderer::modelsReloaded, applyExecutor));
        e.registerReloadListener((barrier, manager, prepProfiler, applyProfiler, prepExecutor, applyExecutor) -> barrier
                .wait(null).thenRunAsync(NodeTextures::clear, applyExecutor));
    }
}

package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.gui.alchemy.AlembicScreen;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.FilteredLabelDisplays;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerKnowledge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;

import dev.architectury.event.EventResult;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.common.entry.type.EntryTypeRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultShapelessDisplay;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@REIPluginClient
public class ArcanaREIPlugin implements REIClientPlugin {

    private static volatile BasicFilteringRule.@Nullable MarkDirty hidden;
    private static boolean refresherAdded;

    @Override
    public void registerBasicEntryFiltering(BasicFilteringRule<?> rule) {
        hidden = rule.hide(() -> {
            List<EntryStack<?>> hide = new ArrayList<>();
            RecipeViewerAspects.hiddenStacks()
                    .forEach(stack -> hide.add(EntryStack.of(AspectEntryDefinition.TYPE, stack)));
            if (!RecipeViewerKnowledge.knowsCrystallization()) {
                RecipeViewerKnowledge.crystals().forEach(stack -> hide.add(EntryStacks.of(stack)));
            }
            return hide;
        });
        if (!refresherAdded) {
            refresherAdded = true;
            RecipeViewerAspects.onDiscoveriesChanged(ArcanaREIPlugin::refreshHidden);
            RecipeViewerKnowledge.onKnowledgeChanged(ArcanaREIPlugin::refreshHidden);
        }
    }

    private static void refreshHidden() {
        BasicFilteringRule.MarkDirty dirty = hidden;
        if (dirty != null) {
            dirty.markDirty();
        }
    }

    @Override
    public void registerItemComparators(ItemComparatorRegistry registry) {
        registry.registerNbt(ArcanaItems.ASPECT_CRYSTAL.get(), ArcanaItems.ESSENCE.get(),
                ArcanaItems.JAR_LABEL.get());
        registry.register((context, stack) -> Objects.hashCode(PhialItem.getAspect(stack)), ArcanaItems.PHIAL.get());
    }

    @Override
    public void registerEntryTypes(EntryTypeRegistry registry) {
        registry.register(AspectEntryDefinition.ID, new AspectEntryDefinition());
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new AspectSourceCategory(AspectSource.maxRows(AspectSource.all())));
        registry.add(new ArcaneCraftingCategory());
        EntryStack<?> table = EntryStacks.of(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get());
        registry.addWorkstations(ArcaneCraftingDisplay.CATEGORY, table);
        registry.addWorkstations(BuiltinPlugin.CRAFTING, table);
        registry.add(new AlchemyCategory());
        registry.addWorkstations(AlchemyDisplay.CATEGORY, EntryStacks.of(ArcanaBlocks.CRUCIBLE.get()));
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        SimpleTransferHandler.IntRange grid = new SimpleTransferHandler.IntRange(ArcaneCraftingTableMenu.GRID_START,
                ArcaneCraftingTableMenu.GRID_END);
        registry.register(new ArcaneCraftingTransferHandler());
        registry.register(SimpleTransferHandler.create(ArcaneCraftingTableMenu.class, BuiltinPlugin.CRAFTING, grid));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        AspectSource.all().forEach(source -> registry.add(new AspectSourceDisplay(source)));
        FilteredLabelDisplays.recipes().forEach(recipe -> registry.add(new DefaultShapelessDisplay(recipe)));
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            ArcaneRecipeView.all(level.getRecipeManager(), level.registryAccess())
                    .forEach(view -> registry.add(new ArcaneCraftingDisplay(view)));
            AlchemyRecipeView.all(level.getRecipeManager(), level.registryAccess())
                    .forEach(view -> registry.add(new AlchemyDisplay(view)));
        }
        registry.registerVisibilityPredicate((category, display) -> display instanceof ArcaneCraftingDisplay arcane &&
                !arcane.view().isShown() ? EventResult.interruptFalse() : EventResult.pass());
        registry.registerVisibilityPredicate((category, display) -> display instanceof AspectSourceDisplay source &&
                !source.source().isShown() ? EventResult.interruptFalse() : EventResult.pass());
        registry.registerVisibilityPredicate((category, display) -> display instanceof AlchemyDisplay alchemy &&
                !alchemy.view().isShown() ? EventResult.interruptFalse() : EventResult.pass());
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerDraggableStackVisitor(new AlembicFilterVisitor());
    }

    /** Dragging an aspect onto an empty, unlocked alembic's tank locks it to that aspect. */
    private static final class AlembicFilterVisitor implements DraggableStackVisitor<AlembicScreen> {

        @Override
        public <R extends Screen> boolean isHandingScreen(R screen) {
            return screen instanceof AlembicScreen;
        }

        private static @Nullable Rectangle area(AlembicScreen screen) {
            Rect2i area = screen.aspectDropArea();
            return area == null ? null : new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight());
        }

        @Override
        public DraggedAcceptorResult acceptDraggedStack(DraggingContext<AlembicScreen> context,
                                                        DraggableStack stack) {
            Rectangle area = area(context.getScreen());
            EntryStack<?> entry = stack.getStack();
            if (area == null || entry.getType() != AspectEntryDefinition.TYPE ||
                    !area.contains(context.getCurrentPosition())) {
                return DraggedAcceptorResult.PASS;
            }
            context.getScreen().dropAspect(entry.<AspectStack>castValue().getAspect());
            return DraggedAcceptorResult.CONSUMED;
        }

        @Override
        public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<AlembicScreen> context,
                                                                  DraggableStack stack) {
            Rectangle area = area(context.getScreen());
            return area == null || stack.getStack().getType() != AspectEntryDefinition.TYPE ? Stream.empty() :
                    Stream.of(BoundsProvider.ofRectangle(area));
        }
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        registry.addEntries(RecipeViewerAspects.stacks().stream()
                .map(stack -> EntryStack.of(AspectEntryDefinition.TYPE, stack))
                .toList());
    }
}

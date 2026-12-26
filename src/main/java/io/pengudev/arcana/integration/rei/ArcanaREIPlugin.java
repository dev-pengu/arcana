package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

import dev.architectury.event.EventResult;
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.EntryTypeRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;
import org.jetbrains.annotations.Nullable;

@REIPluginClient
public class ArcanaREIPlugin implements REIClientPlugin {

    private static volatile BasicFilteringRule.@Nullable MarkDirty hidden;
    private static boolean refresherAdded;

    @Override
    public void registerBasicEntryFiltering(BasicFilteringRule<?> rule) {
        hidden = rule.hide(() -> RecipeViewerAspects.hiddenStacks().stream()
                .<EntryStack<?>>map(stack -> EntryStack.of(AspectEntryDefinition.TYPE, stack))
                .toList());
        if (!refresherAdded) {
            refresherAdded = true;
            RecipeViewerAspects.onDiscoveriesChanged(() -> {
                BasicFilteringRule.MarkDirty dirty = hidden;
                if (dirty != null) {
                    dirty.markDirty();
                }
            });
        }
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
    public void registerEntries(EntryRegistry registry) {
        registry.addEntries(RecipeViewerAspects.stacks().stream()
                .map(stack -> EntryStack.of(AspectEntryDefinition.TYPE, stack))
                .toList());
    }
}

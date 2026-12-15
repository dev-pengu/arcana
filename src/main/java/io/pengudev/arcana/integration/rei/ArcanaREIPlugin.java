package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.EntryTypeRegistry;
import me.shedaniel.rei.forge.REIPluginClient;

@REIPluginClient
public class ArcanaREIPlugin implements REIClientPlugin {

    @Override
    public void registerEntryTypes(EntryTypeRegistry registry) {
        registry.register(AspectEntryDefinition.ID, new AspectEntryDefinition());
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new AspectSourceCategory(AspectSource.maxRows(AspectSource.all())));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        AspectSource.all().forEach(source -> registry.add(new AspectSourceDisplay(source)));
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        registry.addEntries(RecipeViewerAspects.stacks().stream()
                .map(stack -> EntryStack.of(AspectEntryDefinition.TYPE, stack))
                .toList());
    }
}

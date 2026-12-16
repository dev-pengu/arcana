package io.pengudev.arcana.datagen.research;

import io.pengudev.arcana.Constants;

import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's knowledge and arcanum contents.
 *
 * <p>
 * TODO: these are samples to try out the system.
 */
public class ArcanaResearchProvider extends ResearchProvider {

    public ArcanaResearchProvider(PackOutput output) {
        super(output, Constants.MOD_ID);
    }

    @Override
    protected void addResearch() {
        // Knowledge
        ResourceLocation aspectTheory = knowledge("aspect_theory")
                .aspects(aspect(ORDER, 2), aspect(AIR, 2))
                .complexity(1)
                .build();
        ResourceLocation arcaneCrafting = knowledge("arcane_crafting")
                .prerequisites(aspectTheory)
                .aspects(aspect(ORDER, 4), aspect(EARTH, 2), aspect(FIRE, 2))
                .complexity(2)
                .build();

        // Basics tab
        ResourceLocation basics = tab("basics")
                .name("arcana.arcanum.tab.basics")
                .icon(Items.BOOK)
                .sort(0)
                .background(Constants.resource("textures/gui/arcanum/basics.png"))
                .build();

        ResourceLocation aspectTheoryEntry = entry("aspect_theory", basics)
                .knowledge(aspectTheory)
                .at(0, 0)
                .icon(Items.AMETHYST_SHARD)
                .name(Component.literal("Aspect Theory"))
                .description(Component.literal("Everything is made of something."))
                .page(textPage("intro", "Aspect Theory",
                        "Every object in the world is made of aspects: fragments of primal essence bound together."))
                .build();
        entry("arcane_crafting", basics)
                .knowledge(arcaneCrafting)
                .parents(aspectTheoryEntry)
                .at(2, 0)
                .icon(Items.CRAFTING_TABLE)
                .name(Component.literal("Arcane Crafting"))
                .description(Component.literal("Crafting, with a little more magic."))
                .hidden()
                .page(textPage("Arcane Crafting",
                        "With a grasp of aspects, ordinary crafting can be bent to arcane ends."),
                        recipePage(new ResourceLocation("crafting_table"),
                                "A placeholder until the arcane workbench has a recipe."))
                .build();
    }
}

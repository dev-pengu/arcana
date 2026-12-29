package io.pengudev.arcana.datagen.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.research.trigger.AdvancementTrigger;
import io.pengudev.arcana.common.research.trigger.AnyOfTrigger;
import io.pengudev.arcana.common.research.trigger.CraftTrigger;
import io.pengudev.arcana.common.research.trigger.ScanTrigger;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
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
        ResourceLocation aspectTheory = knowledge(ResearchIds.Knowledge.ASPECT_THEORY)
                .aspects(aspect(ORDER, 2), aspect(AIR, 2))
                .complexity(1)
                .build();
        ResourceLocation arcaneCrafting = knowledge(ResearchIds.Knowledge.ARCANE_CRAFTING)
                .prerequisites(aspectTheory)
                .aspects(aspect(ORDER, 4), aspect(EARTH, 2), aspect(FIRE, 2))
                .complexity(2)
                .milestone()
                .build();
        ResourceLocation alchemy = knowledge(ResearchIds.Knowledge.ALCHEMY)
                .prerequisites(aspectTheory)
                .aspects(aspect(FIRE, 4), aspect(WATER, 2))
                .complexity(1)
                .build();
        ResourceLocation crystallization = knowledge(ResearchIds.Knowledge.ASPECT_CRYSTALLIZATION)
                .prerequisites(ResearchIds.Knowledge.ALCHEMY)
                .aspects(aspect(MANA, 2), aspect(CRYSTAL, 2), aspect(MOVEMENT, 2))
                .complexity(2)
                .build();
        ResourceLocation goggles = knowledge(ResearchIds.Knowledge.GOGGLES_OF_REVEALING)
                .prerequisites(arcaneCrafting)
                .aspects(aspect(SENSES, 3), aspect(AURA, 2), aspect(LIGHT, 2))
                .complexity(2)
                .build();
        ResourceLocation elementalAttunement = knowledge("elemental_attunement")
                .prerequisites(aspectTheory)
                .aspects(aspect(AIR, 2), aspect(EARTH, 2), aspect(FIRE, 2), aspect(WATER, 2))
                .unlock(Knowledge.UnlockMethod.PURCHASE)
                .build();
        ResourceLocation strangeOres = knowledge("strange_ores")
                .prerequisites(aspectTheory)
                .aspects(aspect(EARTH, 4), aspect(CRYSTAL, 2))
                .trigger(ScanTrigger.item(Items.AMETHYST_SHARD))
                .build();
        ResourceLocation primalAspects = knowledge(ResearchIds.Knowledge.PRIMAL_ASPECTS)
                .prerequisites(aspectTheory)
                .unlock(Knowledge.UnlockMethod.AUTOMATIC)
                .build();
        ResourceLocation glowingDust = knowledge("glowing_dust")
                .prerequisites(aspectTheory)
                .unlock(Knowledge.UnlockMethod.AUTOMATIC)
                .trigger(ScanTrigger.item(Items.GLOWSTONE_DUST))
                .build();
        ResourceLocation netherHeat = knowledge("nether_heat")
                .prerequisites(aspectTheory)
                .unlock(Knowledge.UnlockMethod.AUTOMATIC)
                .trigger(AnyOfTrigger.of(
                        new AdvancementTrigger(new ResourceLocation("story/enter_the_nether")),
                        ScanTrigger.item(Items.BLAZE_ROD)))
                .build();
        ResourceLocation whispers = knowledge("whispers_beyond")
                .prerequisites(aspectTheory)
                .aspects(aspect(VACUUM, 2), aspect(DARKNESS, 2))
                .complexity(2)
                .corruption(CorruptionType.PERMANENT, 1)
                .corruption(CorruptionType.COMMON, 2)
                .corruption(CorruptionType.TEMPORARY, 5)
                .build();
        ResourceLocation workedWood = knowledge("worked_wood")
                .prerequisites(aspectTheory)
                .unlock(Knowledge.UnlockMethod.AUTOMATIC)
                .trigger(CraftTrigger.tag(new ResourceLocation("planks")))
                .build();

        // Basics tab
        ResourceLocation basics = tab("basics")
                .name("arcana.arcanum.tab.basics")
                .icon(Items.BOOK)
                .sort(0)
                .background(Constants.resource("textures/research/basics_bg.png"))
                .build();

        ResourceLocation introduction = entry("introduction", basics)
                .at(-2, 0)
                .icon(Items.WRITABLE_BOOK)
                .name(Component.literal("The Arcanum"))
                .description(Component.literal("A book that grows with what you learn."))
                .page(textPage("The Arcanum", "Everything you discover about the arcane is written here."))
                .build();
        entry("research_table", basics)
                .parents(introduction)
                .at(-2, -2)
                .icon(ArcanaBlocks.TABLE.get())
                .name(Component.literal("Research Table"))
                .description(Component.literal("Somewhere to think."))
                .page(multiblockPage(ArcanaMultiblocks.RESEARCH_TABLE,
                        "Set two tables side by side and work them with scribing tools."))
                .build();
        ResourceLocation aspectTheoryEntry = entry("aspect_theory", basics)
                .knowledge(aspectTheory)
                .parents(introduction)
                .at(0, 0)
                .icon(Items.AMETHYST_SHARD)
                .name(Component.literal("Aspect Theory"))
                .description(Component.literal("Everything is made of something."))
                .page(textPage("intro", "Aspect Theory",
                        "Every object in the world is made of aspects: fragments of primal essence bound together. " +
                                "Break a thing down far enough and what remains is not matter but meaning: fire, " +
                                "order, life, the urge to grow.\n\nThe primal aspects are six: air, earth, fire, " +
                                "water, order and chaos. Every other aspect is two of these, or two others, " +
                                "joined together. Learning which pairs make which is the first step of any " +
                                "thaumaturge.\n\nA keen eye can read the aspects in any object. With practice, " +
                                "and the right tools, they can be drawn out, stored, and put to use. Most of " +
                                "what follows in this book builds on that idea, so it is worth taking the time " +
                                "to understand it well before moving on.\n\nThis page runs long on purpose, to " +
                                "show how text carries on to the next page when it doesn't fit."),
                        summaryPage("In short", "Everything is made of aspects.",
                                "Six aspects are primal; the rest combine two others.",
                                "Aspects can be read, drawn out and stored."))
                .build();
        ResourceLocation arcaneCraftingEntry = entry("arcane_crafting", basics)
                .knowledge(arcaneCrafting)
                .parents(aspectTheoryEntry)
                .at(2, 0)
                .icon(ArcanaBlocks.ARCANE_CRAFTING_TABLE.get())
                .name(Component.literal("Arcane Crafting"))
                .description(Component.literal("Crafting, with a little more magic."))
                .hidden()
                .page(textPage("Arcane Crafting",
                        "With a grasp of aspects, ordinary crafting can be bent to arcane ends. Some recipes " +
                                "take vis as well as items, drawn from a wand or scepter as the work is done."),
                        multiblockPage(ArcanaMultiblocks.ARCANE_CRAFTING_TABLE,
                                "Strike a table with a wand to make it an arcane crafting table. Set the wand in " +
                                        "the table to pay for arcane recipes; it still crafts as an ordinary " +
                                        "table, too."),
                        summaryPage("In short", "Arcane crafting needs an arcane crafting table.",
                                "Some recipes cost vis as well as items.",
                                "The vis comes from the wand or scepter in the table."))
                .build();
        entry("crucible", basics)
                .knowledge(alchemy)
                .parents(aspectTheoryEntry)
                .at(3, -2)
                .icon(ArcanaBlocks.CRUCIBLE.get())
                .name(Component.literal("Alchemy"))
                .description(Component.literal("Putting those scans to use."))
                .page(multiblockPage(ArcanaMultiblocks.CRUCIBLE,
                        "Strike a cauldron with a casting device to make a crucible."))
                .build();
        entry("goggles_of_revealing", basics)
                .knowledge(goggles)
                .parents(arcaneCraftingEntry)
                .at(4, -2)
                .icon(ArcanaItems.GOGGLES_OF_REVEALING.get())
                .name(Component.literal("Goggles of Revealing"))
                .description(Component.literal("See what the eye alone cannot."))
                .page(textPage("Goggles of Revealing",
                        "Lenses taken from a pair of scanners show the aura as it truly is. Worn, they " +
                                "reveal nodes in full, with their aspects and vis, and ease the strain of " +
                                "working vis: everything costs a little less."),
                        recipePage(Constants.resource("goggles_of_revealing"),
                                "Made at the arcane crafting table, with a little of every primal vis."))
                .build();
        entry("elemental_attunement", basics)
                .knowledge(elementalAttunement)
                .parents(aspectTheoryEntry)
                .at(1, 2)
                .icon(Items.BLAZE_POWDER)
                .name(Component.literal("Elemental Attunement"))
                .description(Component.literal("The four primal elements, in balance."))
                .page(textPage("Elemental Attunement", "Air, earth, fire and water underlie all else."),
                        recipePage(new ResourceLocation("blaze_powder"),
                                "Fire, ground fine. A shapeless recipe, drawn in the crafting grid."))
                .build();
        entry("strange_ores", basics)
                .knowledge(strangeOres)
                .parents(aspectTheoryEntry)
                .at(0, -2)
                .icon(Items.AMETHYST_CLUSTER)
                .name(Component.literal("Strange Ores"))
                .description(Component.literal("Some stones hum with power."))
                .page(textPage("Strange Ores", "Study an unusual crystal to learn more."),
                        recipePage(new ResourceLocation("copper_ingot_from_smelting_raw_copper"),
                                "A smelting recipe, drawn in the furnace."))
                .build();
        entry("primal_aspects", basics)
                .knowledge(primalAspects)
                .parents(aspectTheoryEntry)
                .at(-1, 2)
                .icon(Items.GLOWSTONE)
                .name(Component.literal("Primal Aspects"))
                .description(Component.literal("Learned the moment aspect theory is."))
                .page(textPage("Primal Aspects", "Air, earth, fire, water, order and chaos: the roots of all else."))
                .page(imagePage("The Primal Sphere", Constants.resource("textures/research/elements_diagram.png"),
                        0, 21, 104, 118, null))
                .build();
        entry("glowing_dust", basics)
                .knowledge(glowingDust)
                .parents(aspectTheoryEntry)
                .at(2, -2)
                .icon(Items.GLOWSTONE_DUST)
                .name(Component.literal("Glowing Dust"))
                .description(Component.literal("Learned the moment you study it."))
                .page(textPage("Glowing Dust", "Some things need only be looked at to be understood."))
                .build();
        entry("worked_wood", basics)
                .knowledge(workedWood)
                .parents(aspectTheoryEntry)
                .at(4, 0)
                .icon(Items.OAK_PLANKS)
                .name(Component.literal("Worked Wood"))
                .description(Component.literal("Learned by making something with your own hands."))
                .page(textPage("Worked Wood", "A log split into planks is still a tree, but tamed."),
                        recipePage(new ResourceLocation("alchemy/spruce_log"),
                                "Throw any log into a boiling crucible holding tree, and spruce comes out."))
                .build();
        entry("nether_heat", basics)
                .knowledge(netherHeat)
                .parents(aspectTheoryEntry)
                .at(2, 2)
                .icon(Items.BLAZE_ROD)
                .name(Component.literal("Nether Heat"))
                .description(Component.literal("Learned by going there, or by studying what lives there."))
                .page(textPage("Nether Heat", "Fire runs deeper below than it ever does above."))
                .page(entityPage(EntityType.BLAZE, "Its rods hold the heat long after it dies."))
                .build();
        entry("whispers_beyond", basics)
                .knowledge(whispers)
                .parents(aspectTheoryEntry)
                .at(-1, -2)
                .icon(Items.ECHO_SHARD)
                .name(Component.literal("Whispers Beyond"))
                .description(Component.literal("Some things should not be listened to."))
                .page(textPage("Whispers Beyond",
                        "There are voices in the dark between aspects. Listening to them teaches much, " +
                                "and costs more."))
                .build();
    }
}

package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.item.CompletedResearchNoteItem;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.item.GogglesItem;
import io.pengudev.arcana.common.item.MonocleItem;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.recipe.CustomTags;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;

import com.tterrag.registrate.util.entry.ItemEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;
import static io.pengudev.arcana.datagen.models.ItemModels.arcanumModel;

public class ArcanaItems {

    public static final ItemEntry<ArcanumItem> ARCANUM = REGISTRATE.item("arcanum", ArcanumItem::new)
            .properties(p -> p.stacksTo(1))
            .model((ctx, prov) -> {
                ItemModelBuilder open = arcanumModel(prov, ctx.getName() + "_open");
                arcanumModel(prov, ctx.getName()).override()
                        .predicate(ArcanumItem.OPEN_PROPERTY, 1)
                        .model(open)
                        .end();
            })
            .lang("Arcanum")
            .register();

    public static final ItemEntry<GogglesItem> GOGGLES_OF_REVEALING = REGISTRATE
            .item("goggles_of_revealing", GogglesItem::new)
            .properties(p -> p.stacksTo(1))
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/research_goggles")))
            .tag(CustomTags.CURIOS_HEAD)
            .lang("Goggles of Revealing")
            .register();

    public static final ItemEntry<EssenceItem> ESSENCE = REGISTRATE.item("essence", EssenceItem::new)
            .lang("Essence")
            .register();

    public static final ItemEntry<MonocleItem> RESEARCH_MONOCLE = REGISTRATE
            .item("research_monocle", MonocleItem::new)
            .properties(p -> p.stacksTo(1))
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/research_monocle")))
            .tag(CustomTags.CURIOS_MONOCLE)
            .lang("Research Monocle")
            .register();

    public static final ItemEntry<ScannerItem> SCANNER = REGISTRATE.item("scanner", ScannerItem::new)
            .properties(p -> p.stacksTo(1))
            .model((ctx, prov) -> {
                ModelFile generated = new ModelFile.UncheckedModelFile("item/generated");
                ItemModelBuilder scanning = prov.getBuilder(ctx.getName() + "_scanning")
                        .parent(generated)
                        .renderType("translucent")
                        .texture("layer0", prov.modLoc("item/" + ctx.getName() + "_scanning"))
                        .transforms()
                        .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).scale(0.5F).end()
                        .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).scale(0.5F).end()
                        .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                        .translation(0, 4, 0).scale(0.5F).end()
                        .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                        .translation(0, 4, 0).scale(0.5F).end()
                        .end();
                prov.getBuilder(ctx.getName())
                        .parent(generated)
                        .renderType("translucent")
                        .texture("layer0", prov.modLoc("item/" + ctx.getName()))
                        .override()
                        .predicate(ScannerItem.SCANNING_PROPERTY, 1)
                        .model(scanning)
                        .end();
            })
            .lang("Scanner")
            .register();

    public static final ItemEntry<ScribingToolsItem> SCRIBING_TOOLS = REGISTRATE
            .item("scribing_tools", ScribingToolsItem::new)
            .model((ctx, prov) -> prov.handheld(ctx, prov.modLoc("item/ink")))
            .lang("Scribing Tools")
            .register();

    public static final ItemEntry<ResearchNoteItem> RESEARCH_NOTE = REGISTRATE
            .item("research_note", ResearchNoteItem::new)
            .lang("Research Note")
            .register();

    public static final ItemEntry<CompletedResearchNoteItem> COMPLETED_RESEARCH_NOTE = REGISTRATE
            .item("completed_research_note", CompletedResearchNoteItem::new)
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/research_note_complete")))
            .lang("Completed Research Note")
            .register();

    public static final ItemEntry<Item> JAR_LABEL = REGISTRATE.item("jar_label", Item::new)
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/label")))
            .lang("Jar Label")
            .register();

    public static void init() {}
}

package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.item.CompletedResearchNoteItem;
import io.pengudev.arcana.common.item.CrystalItem;
import io.pengudev.arcana.common.item.EnchantedFilterItem;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.item.GogglesItem;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.item.MonocleItem;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.datagen.PhialOverlayProvider;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;

import com.tterrag.registrate.util.entry.ItemEntry;

import java.util.List;
import java.util.Objects;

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

    public static final ItemEntry<JarLabelItem> JAR_LABEL = REGISTRATE.item("jar_label", JarLabelItem::new)
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/label")))
            .lang("Jar Label")
            .register();

    // Enchanted filters: efficiency and speed levels for essentia pumps, as in the old mod
    public static final ItemEntry<EnchantedFilterItem> ARCANIUM_FILTER = filter("arcanium", "Arcanium", 1, 1);
    public static final ItemEntry<EnchantedFilterItem> SILVERWOOD_FILTER = filter("silverwood", "Silverwood", 2, 0);
    public static final ItemEntry<EnchantedFilterItem> GREATWOOD_FILTER = filter("greatwood", "Greatwood", 0, 2);
    public static final ItemEntry<EnchantedFilterItem> HAWTHORN_FILTER = filter("hawthorn", "Hawthorn", 3, -1);
    public static final ItemEntry<EnchantedFilterItem> DAIR_FILTER = filter("dair", "Dair", 3, -1);
    public static final ItemEntry<EnchantedFilterItem> WILLOW_FILTER = filter("willow", "Willow", -1, 3);
    public static final ItemEntry<EnchantedFilterItem> EUCALYPTUS_FILTER = filter("eucalyptus", "Eucalyptus", -1, 3);

    private static ItemEntry<EnchantedFilterItem> filter(String material, String englishMaterial, int efficiency,
                                                         int speed) {
        return REGISTRATE.item(material + "_filter", p -> new EnchantedFilterItem(p, efficiency, speed))
                .properties(p -> p.stacksTo(1))
                .lang("Enchanted " + englishMaterial + " Filter")
                .register();
    }

    public static final ItemEntry<CrystalItem> ASPECT_CRYSTAL = REGISTRATE.item("aspect_crystal", CrystalItem::new)
            .model((ctx, prov) -> {
                ResourceLocation[] layers = new ResourceLocation[CrystalItem.PALETTE_LAYERS];
                for (int i = 0; i < layers.length; i++) {
                    layers[i] = prov.modLoc("item/crystals/palette/crystal_" + i);
                }
                ItemModelBuilder palette = prov.generated(ctx, layers);
                List<Aspect> own = CrystalItem.aspectsWithOwnTexture();
                for (int i = 0; i < own.size(); i++) {
                    ResourceLocation id = Objects.requireNonNull(own.get(i).id());
                    ItemModelBuilder model = prov.getBuilder("item/" + ctx.getName() + "/" + id.getPath())
                            .parent(new ModelFile.UncheckedModelFile("item/generated"))
                            .texture("layer0", prov.modLoc(CrystalItem.ownTexture(id)));
                    palette.override().predicate(CrystalItem.TEXTURE_PROPERTY, i + 1).model(model).end();
                }
            })
            .tag(CustomTags.ASPECT_CRYSTALS)
            .lang("Aspect Crystal")
            .register();

    public static final ItemEntry<PhialItem> PHIAL = REGISTRATE.item("phial", PhialItem::new)
            .model((ctx, prov) -> {
                ItemModelBuilder empty = prov.generated(ctx, prov.modLoc("item/empty_phial"));
                for (int amount = 1; amount <= PhialItem.CAPACITY; amount++) {
                    ResourceLocation overlay = PhialOverlayProvider.texture(amount);
                    prov.existingFileHelper.trackGenerated(overlay, PackType.CLIENT_RESOURCES, ".png", "textures");
                    ItemModelBuilder filled = prov.getBuilder("item/" + ctx.getName() + "/" + amount)
                            .parent(new ModelFile.UncheckedModelFile("item/generated"))
                            .texture("layer0", prov.modLoc("item/essentia_phial"))
                            .texture("layer1", overlay);
                    empty.override().predicate(PhialItem.AMOUNT_PROPERTY, amount).model(filled).end();
                }
            })
            .lang("Empty Phial")
            .register();

    public static void init() {}
}

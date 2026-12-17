package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.item.ArcanumItem;

import net.minecraftforge.client.model.generators.ItemModelBuilder;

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

    public static void init() {}
}

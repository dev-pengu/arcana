package io.pengudev.arcana.datagen.models;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ItemModels {

    /**
     * A model drawn by {@link io.pengudev.arcana.client.render.ArcanumItemRenderer} in hand and on
     * the head, and as the flat sprite {@code item/<name>} everywhere else. The hand placements
     * start from {@code item/generated}'s, since the 3D book faces the same way as the sprite.
     */
    public static ItemModelBuilder arcanumModel(RegistrateItemModelProvider prov, String name) {
        ResourceLocation sprite = prov.modLoc("item/" + name);
        ItemModelBuilder flat = prov.nested()
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", sprite);
        ItemModelBuilder held = prov.nested()
                .parent(new ModelFile.UncheckedModelFile("builtin/entity"))
                .texture("particle", sprite)
                .transforms()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                .translation(0, 3, 1).scale(0.55F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                .rotation(0, -90, 25).translation(-1.0F, 4.5F, 1.13F).scale(0.68F).end()
                .transform(ItemDisplayContext.HEAD)
                .rotation(0, 180, 0).translation(0, 13, 7).end()
                .end();
        return prov.getBuilder(name)
                .guiLight(BlockModel.GuiLight.FRONT)
                .texture("particle", sprite)
                .customLoader(SeparateTransformsModelBuilder::begin)
                .base(held)
                .perspective(ItemDisplayContext.GUI, flat)
                .perspective(ItemDisplayContext.GROUND, flat)
                .perspective(ItemDisplayContext.FIXED, flat)
                .end();
    }
}

package io.pengudev.arcana.datagen.models;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockModelBuilder;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.function.Function;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BlockModels {

    private static BlockModelBuilder cube(RegistrateBlockstateProvider prov, String name,
                                          Function<Direction, String> textures) {
        return cube(prov, name, textures, false);
    }

    /** A full cube with a texture per side; tinted cubes take their whole color from the block color handler. */
    private static BlockModelBuilder cube(RegistrateBlockstateProvider prov, String name,
                                          Function<Direction, String> textures, boolean tinted) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/" + textures.apply(Direction.EAST)));
        model.element().allFaces((side, face) -> {
            face.texture("#" + side.getName()).cullface(side);
            if (tinted) {
                face.tintindex(0);
            }
        }).end();
        for (Direction side : Direction.values()) {
            model.texture(side.getName(), prov.modLoc("block/" + textures.apply(side)));
        }
        return model;
    }

    /**
     * Tainted goo's shape: one pixel per unit, hanging down from the top of the block for gas, resting on the bottom
     * for liquid. Faces that don't reach the block's edge aren't culled by neighbors.
     *
     * @param uvScale how much of the texture a whole face shows: 1 for all of it, 0.5 for a quarter, as vanilla
     *                draws its double-size flowing fluid textures so their pixels match the world's
     */
    public static BlockModelBuilder gooLayers(RegistrateBlockstateProvider prov, String name, int units, int maxUnits,
                                              boolean hanging, ResourceLocation texture, float uvScale) {
        BlockModelBuilder model = prov.models().withExistingParent(name + "_" + units, prov.mcLoc("block/block"))
                .renderType("translucent")
                .texture("particle", texture)
                .texture("texture", texture);
        float depth = 16.0F * units / maxUnits;
        float bottom = hanging ? 16 - depth : 0;
        float top = hanging ? 16 : depth;
        Direction open = hanging ? Direction.DOWN : Direction.UP;
        model.element().from(0, bottom, 0).to(16, top, 16)
                .allFaces((side, face) -> {
                    face.texture("#texture");
                    // The UVs vanilla would work out from the shape, scaled.
                    if (side.getAxis().isHorizontal()) {
                        face.uvs(0, (16 - top) * uvScale, 16 * uvScale, (16 - bottom) * uvScale);
                    } else {
                        face.uvs(0, 0, 16 * uvScale, 16 * uvScale);
                    }
                    if (side != open || units == maxUnits) {
                        face.cullface(side);
                    }
                }).end();
        return model;
    }

    public static void treeSaplingModel(DataGenContext<Item, BlockItem> context,
                                        RegistrateItemModelProvider provider) {
        provider.generated(context, provider.modLoc("block/" + provider.name(context)));
    }

    public static void createCrossBlockState(DataGenContext<Block, ? extends Block> ctx,
                                             RegistrateBlockstateProvider prov) {
        prov.simpleBlock(ctx.getEntry(), prov.models().cross(ctx.getName(), prov.blockTexture(ctx.getEntry())));
    }
}

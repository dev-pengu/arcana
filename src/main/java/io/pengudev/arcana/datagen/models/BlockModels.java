package io.pengudev.arcana.datagen.models;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockModelBuilder;

import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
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

  public static void treeSaplingModel(DataGenContext<Item, BlockItem> context,
      RegistrateItemModelProvider provider) {
    provider.generated(context, provider.modLoc("block/" + provider.name(context)));
  }

  public static void createCrossBlockState(DataGenContext<Block, ? extends Block> ctx,
      RegistrateBlockstateProvider prov) {
    prov.simpleBlock(ctx.getEntry(), prov.models().cross(ctx.getName(), prov.blockTexture(ctx.getEntry())));
  }
}

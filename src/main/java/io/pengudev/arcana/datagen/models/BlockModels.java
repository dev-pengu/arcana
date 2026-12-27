package io.pengudev.arcana.datagen.models;

import io.pengudev.arcana.common.block.AdvancedEssentiaPipeBlock;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.PipeTier;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.MultiPartBlockStateBuilder;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Arrays;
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
     * A pipe's multipart blockstate: the {@code <base>_middle} model always, and the {@code <base>_side} model (an
     * arm pointing north) turned to each connected side.
     */
    public static void pipe(RegistrateBlockstateProvider prov, Block block, String base) {
        pipe(prov, block, base + "_middle", base + "_side");
    }

    /** A pipe's multipart blockstate from a middle model and a north-pointing arm model. */
    public static void pipe(RegistrateBlockstateProvider prov, Block block, String middleModel, String sideModel) {
        ModelFile middle = prov.models().getExistingFile(prov.modLoc(middleModel));
        ModelFile side = prov.models().getExistingFile(prov.modLoc(sideModel));
        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(block);
        builder.part().modelFile(middle).addModel().end();
        for (Direction direction : Direction.values()) {
            builder.part().modelFile(side).rotationX(armX(direction)).rotationY(armY(direction)).uvLock(true).addModel()
                    .condition(BaseEssentiaPipeBlock.CONNECTIONS.get(direction), true).end();
        }
    }

    /**
     * The essentia pump's multipart blockstate: its middle always, the target arm on its front when joined there,
     * and the plain arm on any other joined side (its back).
     */
    public static void pump(RegistrateBlockstateProvider prov, Block block) {
        ModelFile middle = prov.models().getExistingFile(prov.modLoc("block/pipe/essentia_pump_middle"));
        ModelFile side = prov.models().getExistingFile(prov.modLoc("block/pipe/essentia_pump_side"));
        ModelFile target = prov.models().getExistingFile(prov.modLoc("block/pipe/essentia_pump_target_side"));
        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(block);
        builder.part().modelFile(middle).addModel().end();
        for (Direction direction : Direction.values()) {
            int x = armX(direction);
            int y = armY(direction);
            Direction[] others = Arrays.stream(Direction.values()).filter(other -> other != direction)
                    .toArray(Direction[]::new);
            builder.part().modelFile(target).rotationX(x).rotationY(y).uvLock(true).addModel()
                    .condition(BaseEssentiaPipeBlock.CONNECTIONS.get(direction), true)
                    .condition(EssentiaPumpBlock.FACING, direction).end();
            builder.part().modelFile(side).rotationX(x).rotationY(y).uvLock(true).addModel()
                    .condition(BaseEssentiaPipeBlock.CONNECTIONS.get(direction), true)
                    .condition(EssentiaPumpBlock.FACING, others).end();
        }
    }

    /** An advanced pipe: a pipe, with a pump drawn over the end of each arm in extract mode. */
    public static void advancedPipe(RegistrateBlockstateProvider prov, Block block) {
        pipe(prov, block, "block/pipe/advanced_essentia_pipe");
        ModelFile extract = prov.models().getExistingFile(prov.modLoc("block/pipe/advanced_essentia_pipe_extract"));
        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(block);
        for (Direction direction : Direction.values()) {
            builder.part().modelFile(extract).rotationX(armX(direction)).rotationY(armY(direction)).uvLock(false)
                    .addModel().condition(AdvancedEssentiaPipeBlock.EXTRACT.get(direction), true).end();
        }
    }

    /**
     * A valve or conduit, shared between pipe tiers: its middle and arms in the look of the tier it belongs to (the
     * basic look until it joins one).
     */
    public static void controlPipe(RegistrateBlockstateProvider prov, Block block, String name) {
        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(block);
        for (PipeTier tier : PipeTier.values()) {
            boolean advanced = tier == PipeTier.ADVANCED;
            ModelFile middle = prov.models().getExistingFile(prov.modLoc("block/pipe/" + name + "_middle" +
                    (advanced ? "_advanced" : "")));
            ModelFile side = prov.models().getExistingFile(prov.modLoc(advanced ?
                    "block/pipe/advanced_essentia_pipe_side" : "block/pipe/essentia_pipe_side"));
            builder.part().modelFile(middle).addModel().condition(PipeTier.PROPERTY, tier).end();
            for (Direction direction : Direction.values()) {
                builder.part().modelFile(side).rotationX(armX(direction)).rotationY(armY(direction)).uvLock(true)
                        .addModel().condition(BaseEssentiaPipeBlock.CONNECTIONS.get(direction), true)
                        .condition(PipeTier.PROPERTY, tier).end();
            }
        }
    }

    /** The x rotation that turns a north-pointing arm model to a side. */
    private static int armX(Direction direction) {
        return direction == Direction.UP ? 270 : direction == Direction.DOWN ? 90 : 0;
    }

    /** The y rotation that turns a north-pointing arm model to a side. */
    private static int armY(Direction direction) {
        return direction.getAxis().isHorizontal() ? ((int) direction.toYRot() + 180) % 360 : 0;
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

package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.research.page.EntryPages;
import io.pengudev.arcana.common.research.page.MultiblockPage;
import io.pengudev.arcana.module.MultiblockAPI;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockKey;
import io.pengudev.arcana.multiblock.MultiblockMatch;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.EntryPage;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonParser;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Finding multiblocks in the world, and the {@code arcana:multiblock} page type. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class MultiblockGameTests {

    /** An L of stone and dirt with glass on top of one corner: it looks different in every rotation. */
    private static final Multiblock CORNER = new Multiblock(Constants.resource("test_corner"),
            List.of(List.of("SD", "S "), List.of(" G")),
            Map.of('S', MultiblockKey.block(() -> Blocks.STONE),
                    'D', MultiblockKey.block(() -> Blocks.DIRT),
                    'G', MultiblockKey.block(() -> Blocks.GLASS)),
            () -> Items.STICK, () -> Component.literal("Corner"), (level, match, clicked, player, item) -> {}, null);

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    /** Builds the pattern turned by the rotation, with its corner at origin. */
    private static void build(GameTestHelper helper, Multiblock multiblock, BlockPos origin, Rotation rotation) {
        for (Multiblock.Cell cell : multiblock.cells()) {
            Block block = cell.key().displayStates().get(0).getBlock();
            helper.getLevel().setBlockAndUpdate(origin.offset(cell.offset().rotate(rotation)),
                    block.defaultBlockState());
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void foundInEveryRotationFromAnyOfItsBlocks(GameTestHelper helper) {
        checkEquals(helper, 2, CORNER.width(), "width");
        checkEquals(helper, 2, CORNER.depth(), "depth");
        checkEquals(helper, 2, CORNER.height(), "height");
        checkEquals(helper, 4, CORNER.cells().size(), "cells, without the spaces");
        checkEquals(helper, 2, CORNER.counts().get(CORNER.key().get('S')), "two stone");

        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        for (Rotation rotation : Rotation.values()) {
            build(helper, CORNER, origin, rotation);
            for (Multiblock.Cell cell : CORNER.cells()) {
                BlockPos clicked = origin.offset(cell.offset().rotate(rotation));
                Optional<MultiblockMatch> match = CORNER.find(helper.getLevel(), clicked);
                check(helper, match.isPresent(), "found turned " + rotation + " from " + cell.offset());
                checkEquals(helper, rotation, match.get().rotation(), "the rotation");
                checkEquals(helper, origin, match.get().origin(), "the corner");
                check(helper, match.get().positions().contains(clicked), "the clicked block is in it");
            }
            BlockPos glass = origin.offset(new BlockPos(1, 1, 0).rotate(rotation));
            helper.getLevel().setBlockAndUpdate(glass, Blocks.AIR.defaultBlockState());
            check(helper, CORNER.find(helper.getLevel(), origin).isEmpty(), "not found without its glass");
            for (Multiblock.Cell cell : CORNER.cells()) {
                helper.getLevel().setBlockAndUpdate(origin.offset(cell.offset().rotate(rotation)),
                        Blocks.AIR.defaultBlockState());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aMirroredBuildIsNotFound(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(2, 1, 2));
        // the L with its dirt on the other side, which no rotation gives
        helper.getLevel().setBlockAndUpdate(origin, Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(origin.west(), Blocks.DIRT.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(origin.south(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(origin.west().above(), Blocks.GLASS.defaultBlockState());
        check(helper, CORNER.find(helper.getLevel(), origin).isEmpty(), "a mirror image isn't a rotation");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void researchTableIsRegisteredThroughTheEvent(GameTestHelper helper) {
        MultiblockAPI api = ArcanaAPI.get().multiblocks();
        Multiblock table = api.get(Constants.resource("research_table"));
        check(helper, table == ArcanaMultiblocks.RESEARCH_TABLE, "registered by id");
        check(helper, api.all().contains(table), "listed with the rest");
        check(helper, table.uses(ArcanaBlocks.TABLE.get().defaultBlockState()), "made of tables");
        check(helper, !table.uses(Blocks.STONE.defaultBlockState()), "not of stone");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, ArcanaBlocks.TABLE.get().defaultBlockState());
        check(helper, api.find(helper.getLevel(), pos).isEmpty(), "one table is nothing");
        helper.getLevel().setBlockAndUpdate(pos.south(), ArcanaBlocks.TABLE.get().defaultBlockState());
        Optional<MultiblockMatch> match = api.find(helper.getLevel(), pos);
        check(helper, match.isPresent() && match.get().multiblock() == table, "two tables north to south count");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aPatternMustUseItsKey(GameTestHelper helper) {
        try {
            new Multiblock(Constants.resource("test_bad"), List.of(List.of("AB")),
                    Map.of('A', MultiblockKey.block(() -> Blocks.STONE)), () -> Items.STICK,
                    () -> Component.literal("Bad"), (level, match, clicked, player, item) -> {}, null);
            helper.fail("'B' isn't in the key");
        } catch (IllegalArgumentException expected) {
            helper.succeed();
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void multiblockPagesReadWhatTheyWrite(GameTestHelper helper) {
        MultiblockPage full = new MultiblockPage("build", new ArcanumText("Table"),
                Constants.resource("research_table"), new ArcanumText("Two tables."));
        EntryPage read = EntryPages.read(JsonParser.parseString(full.serialize().toString()).getAsJsonObject());
        checkEquals(helper, full, read, "a multiblock page with everything");

        EntryPage other = EntryPages.read(JsonParser.parseString("""
                {"type": "arcana:multiblock", "multiblock": "othermod:altar"}
                """).getAsJsonObject());
        checkEquals(helper, new MultiblockPage("", null, new ResourceLocation("othermod", "altar"), null), other,
                "another mod's multiblock isn't checked");
        helper.succeed();
    }
}

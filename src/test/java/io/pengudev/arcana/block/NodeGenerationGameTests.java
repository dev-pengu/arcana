package io.pengudev.arcana.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaFeatures;
import io.pengudev.arcana.common.worldgen.AuraNodeConfiguration;
import io.pengudev.arcana.common.worldgen.AuraNodeConfiguration.BiomeOverride;
import io.pengudev.arcana.common.worldgen.AuraNodeFeature;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

/** Rolling a generated node's type: the special roll, the pools' weights and the biome overrides. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class NodeGenerationGameTests {

    private static final int ROLLS = 2000;

    private static AuraNodeConfiguration config(int specialRarity, List<BiomeOverride> overrides) {
        return new AuraNodeConfiguration(specialRarity, overrides, Map.of(NodeModifier.NORMAL, 1),
                ConstantInt.of(1), ConstantInt.of(20), ConstantInt.of(2));
    }

    private static Holder<Biome> biome(GameTestHelper helper) {
        return helper.getLevel().getBiome(helper.absolutePos(BlockPos.ZERO));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void hugeRarityGivesOnlyNormalNodes(GameTestHelper helper) {
        AuraNodeConfiguration config = config(Integer.MAX_VALUE, List.of());
        RandomSource random = RandomSource.create(1);
        for (int i = 0; i < ROLLS; i++) {
            NodeType type = AuraNodeFeature.pickType(config, biome(helper), random);
            if (!ArcanaNodeTypes.NORMAL.equals(type)) {
                helper.fail("Expected only normal nodes, got " + type);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void rarityOfOneGivesOnlySpecialNodes(GameTestHelper helper) {
        AuraNodeConfiguration config = config(1, List.of());
        RandomSource random = RandomSource.create(2);
        boolean sawEldritch = false;
        for (int i = 0; i < ROLLS; i++) {
            NodeType type = AuraNodeFeature.pickType(config, biome(helper), random);
            if (type == null || !type.generation().special() || ArcanaNodeTypes.TAINTED.equals(type)) {
                helper.fail("Expected a special node that isn't tainted, got " + type);
                return;
            }
            sawEldritch |= ArcanaNodeTypes.ELDRITCH.equals(type);
        }
        if (!sawEldritch) {
            helper.fail("Never rolled an eldritch node");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void certainBiomeOverrideAlwaysApplies(GameTestHelper helper) {
        AuraNodeConfiguration config = config(Integer.MAX_VALUE, List.of(
                new BiomeOverride(HolderSet.direct(biome(helper)), ArcanaNodeTypes.TAINTED.id(), 1F)));
        RandomSource random = RandomSource.create(3);
        for (int i = 0; i < ROLLS; i++) {
            NodeType type = AuraNodeFeature.pickType(config, biome(helper), random);
            if (!ArcanaNodeTypes.TAINTED.equals(type)) {
                helper.fail("Expected only tainted nodes, got " + type);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void biomeOverrideAppliesAboutItsChance(GameTestHelper helper) {
        AuraNodeConfiguration config = config(Integer.MAX_VALUE, List.of(
                new BiomeOverride(HolderSet.direct(biome(helper)), ArcanaNodeTypes.TAINTED.id(), 0.5F)));
        RandomSource random = RandomSource.create(4);
        int tainted = 0;
        for (int i = 0; i < ROLLS; i++) {
            if (ArcanaNodeTypes.TAINTED.equals(AuraNodeFeature.pickType(config, biome(helper), random))) {
                tainted++;
            }
        }
        if (tainted < ROLLS * 0.45 || tainted > ROLLS * 0.55) {
            helper.fail("Expected about half tainted, got " + tainted + " of " + ROLLS);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void overrideInOtherBiomeNeverApplies(GameTestHelper helper) {
        AuraNodeConfiguration config = config(Integer.MAX_VALUE, List.of(
                new BiomeOverride(HolderSet.direct(), ArcanaNodeTypes.TAINTED.id(), 1F)));
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < ROLLS; i++) {
            NodeType type = AuraNodeFeature.pickType(config, biome(helper), random);
            if (!ArcanaNodeTypes.NORMAL.equals(type)) {
                helper.fail("Expected only normal nodes, got " + type);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void overridesNeverReplaceProtectedTypes(GameTestHelper helper) {
        AuraNodeConfiguration config = config(1, List.of(
                new BiomeOverride(HolderSet.direct(biome(helper)), ArcanaNodeTypes.TAINTED.id(), 1F)));
        RandomSource random = RandomSource.create(6);
        int pure = 0;
        for (int i = 0; i < ROLLS; i++) {
            NodeType type = AuraNodeFeature.pickType(config, biome(helper), random);
            if (ArcanaNodeTypes.PURE.equals(type)) {
                pure++;
            } else if (!ArcanaNodeTypes.TAINTED.equals(type)) {
                helper.fail("Expected only pure or tainted nodes, got " + type);
                return;
            }
        }
        if (pure == 0) {
            helper.fail("No pure node survived the tainted override");
        }
        helper.succeed();
    }

    /** Runs the node feature at the given spot with height 0, so the node goes exactly there. */
    private static boolean generateAt(GameTestHelper helper, BlockPos pos) {
        AuraNodeConfiguration config = new AuraNodeConfiguration(60, List.of(), Map.of(NodeModifier.NORMAL, 1),
                ConstantInt.of(1), ConstantInt.of(20), ConstantInt.of(0));
        ServerLevel level = helper.getLevel();
        return ArcanaFeatures.AURA_NODE.get().place(config, level, level.getChunkSource().getGenerator(),
                RandomSource.create(7), helper.absolutePos(pos));
    }

    private static void checkNodeAt(GameTestHelper helper, BlockPos pos) {
        if (ArcanaAPI.get().node().getNode(helper.getLevel(), helper.absolutePos(pos)) == null) {
            helper.fail("Expected a node at " + pos);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void generatedNodeReplacesAFlower(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(pos, Blocks.POPPY);
        if (!generateAt(helper, pos)) {
            helper.fail("The node didn't generate over a flower");
        }
        checkNodeAt(helper, pos);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void generatedNodeRemovesBothHalvesOfTallGrass(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
        BlockState lower = Blocks.TALL_GRASS.defaultBlockState();
        helper.setBlock(pos, lower);
        helper.setBlock(pos.above(), lower.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        if (!generateAt(helper, pos)) {
            helper.fail("The node didn't generate over tall grass");
        }
        checkNodeAt(helper, pos);
        helper.assertBlockPresent(Blocks.AIR, pos.above());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void generatedNodeDoesNotReplaceSolidBlocksOrWater(GameTestHelper helper) {
        BlockPos stone = new BlockPos(1, 2, 1);
        BlockPos water = new BlockPos(2, 2, 1);
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(water, Blocks.WATER);
        if (generateAt(helper, stone) || generateAt(helper, water)) {
            helper.fail("The node generated over stone or water");
        }
        helper.assertBlockPresent(Blocks.STONE, stone);
        helper.assertBlockPresent(Blocks.WATER, water);
        helper.succeed();
    }
}

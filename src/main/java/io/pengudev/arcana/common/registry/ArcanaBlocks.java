package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.AdvancedEssentiaPipeBlock;
import io.pengudev.arcana.common.block.AlembicBlock;
import io.pengudev.arcana.common.block.ArcanaLogBlock;
import io.pengudev.arcana.common.block.ArcanaStandingSignBlock;
import io.pengudev.arcana.common.block.ArcanaWallSignBlock;
import io.pengudev.arcana.common.block.ArcanaWoodBlock;
import io.pengudev.arcana.common.block.ArcaneCraftingTableBlock;
import io.pengudev.arcana.common.block.AspectCrystallizerBlock;
import io.pengudev.arcana.common.block.AthanorBlock;
import io.pengudev.arcana.common.block.AuraNodeBlock;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.block.EssentiaConduitBlock;
import io.pengudev.arcana.common.block.EssentiaControlPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.block.EssentiaValveBlock;
import io.pengudev.arcana.common.block.EssentiaWindowPipeBlock;
import io.pengudev.arcana.common.block.JarBlock;
import io.pengudev.arcana.common.block.JarType;
import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.block.TableBlock;
import io.pengudev.arcana.common.block.TablePart;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.JarBlockItem;
import io.pengudev.arcana.common.item.ShimmeringBlockItem;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.datagen.models.BlockModels;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.OakTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;

import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import java.util.Locale;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaBlocks {

    public static final BlockEntry<ResearchTableBlock> RESEARCH_TABLE = REGISTRATE
            .block("research_table", ResearchTableBlock::new)
            .initialProperties(() -> Blocks.OAK_PLANKS)
            .properties(p -> p.noOcclusion().strength(2.5F).sound(SoundType.WOOD))
            .blockstate((ctx, prov) -> prov.getVariantBuilder(ctx.get()).forAllStates(state -> {
                boolean main = state.getValue(ResearchTableBlock.PART) == TablePart.MAIN;
                String name = main ?
                        state.getValue(ResearchTableBlock.INK) ? "research_table_ink" : "research_table" :
                        state.getValue(ResearchTableBlock.PAPER) ? "research_table_component_paper" :
                                "research_table_component";
                ModelFile model = prov.models().getExistingFile(prov.modLoc("block/" + name));
                return ConfiguredModel.builder()
                        .modelFile(model)
                        .rotationY(((int) state.getValue(ResearchTableBlock.FACING).toYRot() + 180) % 360)
                        .build();
            }))
            .loot((loot, block) -> loot.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .add(LootItem.lootTableItem(block))
                    .when(ExplosionCondition.survivesExplosion())
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                            .setProperties(StatePropertiesPredicate.Builder.properties()
                                    .hasProperty(ResearchTableBlock.PART, TablePart.MAIN))))))
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .lang("Research Table")
            .item()
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/research_table_item")))
            .build()
            .register();

    public static final BlockEntry<AuraNodeBlock> AURA_NODE = REGISTRATE
            .block("aura_node", AuraNodeBlock::new)
            .properties(p -> p.noCollission().noOcclusion().noLootTable().strength(2.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK).lightLevel(state -> 5)
                    .isValidSpawn((state, level, pos, entity) -> false))
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(), prov.models().getBuilder(ctx.getName())
                    .texture("particle", prov.mcLoc("item/barrier"))))
            .loot((loot, block) -> {})
            .lang("Aura Node")
            .register();

    public static final BlockEntry<TableBlock> TABLE = REGISTRATE
            .block("table", TableBlock::new)
            .initialProperties(() -> Blocks.OAK_PLANKS)
            .properties(p -> p.noOcclusion().strength(2.0F).sound(SoundType.WOOD))
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/table")), 180))
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .lang("Table")
            .simpleItem()
            .register();

    public static final BlockEntry<ArcaneCraftingTableBlock> ARCANE_CRAFTING_TABLE = REGISTRATE
            .block("arcane_crafting_table", ArcaneCraftingTableBlock::new)
            .initialProperties(() -> Blocks.OAK_PLANKS)
            .properties(p -> p.noOcclusion().strength(2.5F).sound(SoundType.WOOD))
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/arcane_crafting_table"))))
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .lang("Arcane Crafting Table")
            .simpleItem()
            .register();

    public static final BlockEntry<CrucibleBlock> CRUCIBLE = REGISTRATE
            .block("crucible", CrucibleBlock::new)
            .initialProperties(() -> Blocks.CAULDRON)
            .properties(p -> p.mapColor(MapColor.STONE).noOcclusion().strength(2.0F).requiresCorrectToolForDrops())
            .blockstate((ctx, prov) -> prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel
                    .builder()
                    .modelFile(prov.models().getExistingFile(prov.modLoc(crucibleModel(
                            state.getValue(CrucibleBlock.WATER)))))
                    .build()))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Crucible")
            .simpleItem()
            .register();

    public static final BlockEntry<AlembicBlock> ALEMBIC = REGISTRATE
            .block("alembic", AlembicBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.mapColor(MapColor.STONE).noOcclusion().strength(3.0F).requiresCorrectToolForDrops())
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/alembic"))))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Alembic")
            .simpleItem()
            .register();

    public static final BlockEntry<AspectCrystallizerBlock> ASPECT_CRYSTALLIZER = REGISTRATE
            .block("aspect_crystallizer", AspectCrystallizerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.mapColor(MapColor.STONE).noOcclusion().strength(3.0F).requiresCorrectToolForDrops())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(), prov.models()
                    .withExistingParent(ctx.getName(), prov.modLoc("block/" + ctx.getName() + "_base"))
                    .renderType("translucent")
                    .texture("1", prov.modLoc("block/" + ctx.getName()))
                    .texture("particle", prov.modLoc("block/" + ctx.getName()))))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Aspect Crystallizer")
            .simpleItem()
            .register();

    public static final BlockEntry<AthanorBlock> ATHANOR = REGISTRATE
            .block("athanor", AthanorBlock::new)
            .initialProperties(() -> Blocks.FURNACE)
            .properties(p -> p.mapColor(MapColor.NETHER).noOcclusion())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(), state -> prov.models().getExistingFile(
                    prov.modLoc(state.getValue(AthanorBlock.LIT) ? "block/athanor_lit" : "block/athanor"))))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Athanor")
            .simpleItem()
            .register();

    private static String crucibleModel(int water) {
        if (water == 0) {
            return "block/crucible";
        }
        return water == CrucibleBlock.SEGMENTS ? "block/crucible_full" : "block/crucible_water_" + water;
    }

    public static final BlockEntry<JarBlock> JAR = jar(JarType.NORMAL);
    public static final BlockEntry<JarBlock> PRESSURE_JAR = jar(JarType.PRESSURE);
    public static final BlockEntry<JarBlock> SECURE_JAR = jar(JarType.SECURE);
    public static final BlockEntry<JarBlock> VACUUM_JAR = jar(JarType.VACUUM);
    public static final BlockEntry<JarBlock> VOID_JAR = jar(JarType.VOID);
    public static final BlockEntry<JarBlock> CREATIVE_JAR = jar(JarType.CREATIVE);

    private static BlockEntry<JarBlock> jar(JarType type) {
        var builder = REGISTRATE
                .block(type.getId(), p -> new JarBlock(p, type))
                .initialProperties(() -> Blocks.GLASS)
                .properties(p -> p.mapColor(MapColor.NONE).noOcclusion().strength(0.3F).sound(ArcanaSounds.JAR)
                        .isValidSpawn((state, level, pos, entity) -> false)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                        .forceSolidOn())
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(),
                        prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .loot((loot, block) -> loot.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(block).apply(CopyNbtFunction
                                .copyData(ContextNbtProvider.BLOCK_ENTITY)
                                .copy(JarBlockEntity.TAG_ASPECT, "BlockEntityTag." + JarBlockEntity.TAG_ASPECT)
                                .copy(JarBlockEntity.TAG_AMOUNT, "BlockEntityTag." + JarBlockEntity.TAG_AMOUNT)
                                .copy(JarBlockEntity.TAG_LABEL, "BlockEntityTag." + JarBlockEntity.TAG_LABEL))))))
                .lang(type.getEnglishName());
        return (type.isCreative() ? builder.item(ShimmeringBlockItem::new).build() :
                builder.item(JarBlockItem::new).build()).register();
    }

    public static final BlockEntry<EssentiaPipeBlock> ESSENTIA_PIPE = REGISTRATE
            .block("essentia_pipe", EssentiaPipeBlock::new)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion().strength(0.5F).sound(SoundType.METAL)
                    .isRedstoneConductor((state, level, pos) -> false).forceSolidOn())
            .blockstate((ctx, prov) -> BlockModels.pipe(prov, ctx.get(), "block/pipe/essentia_pipe"))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Essentia Pipe")
            .item()
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                    prov.modLoc("block/pipe/essentia_pipe_inventory")))
            .build()
            .register();

    public static final BlockEntry<EssentiaWindowPipeBlock> ESSENTIA_WINDOW_PIPE = REGISTRATE
            .block("essentia_window_pipe", EssentiaWindowPipeBlock::new)
            .properties(p -> p.mapColor(MapColor.NONE).noOcclusion().strength(0.5F).sound(SoundType.GLASS)
                    .isRedstoneConductor((state, level, pos) -> false).forceSolidOn())
            .blockstate((ctx, prov) -> BlockModels.pipe(prov, ctx.get(), "block/pipe/essentia_window_middle",
                    "block/pipe/essentia_window_side"))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Essentia Window Pipe")
            .item()
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/essentia_tube_window")))
            .build()
            .register();

    public static final BlockEntry<AdvancedEssentiaPipeBlock> ADVANCED_ESSENTIA_PIPE = REGISTRATE
            .block("advanced_essentia_pipe", AdvancedEssentiaPipeBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_PURPLE).noOcclusion().strength(0.5F).sound(SoundType.METAL)
                    .isRedstoneConductor((state, level, pos) -> false).forceSolidOn())
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate((ctx, prov) -> BlockModels.advancedPipe(prov, ctx.get()))
            .lang("Advanced Essentia Pipe")
            .item()
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                    prov.modLoc("block/pipe/advanced_essentia_pipe_inventory")))
            .build()
            .register();

    public static final BlockEntry<EssentiaValveBlock> ESSENTIA_VALVE = controlPipe("essentia_valve",
            EssentiaValveBlock::new, "Essentia Valve");
    public static final BlockEntry<EssentiaConduitBlock> ESSENTIA_CONDUIT = controlPipe("essentia_conduit",
            EssentiaConduitBlock::new, "Essentia Conduit");

    /** A valve or conduit: a cube on a pipe, with its own middle and inventory models and the pipe's arms. */
    private static <T extends EssentiaControlPipeBlock> BlockEntry<T> controlPipe(String name,
                                                                                  NonNullFunction<BlockBehaviour.Properties, T> factory,
                                                                                  String lang) {
        return REGISTRATE
                .block(name, factory)
                .properties(p -> p.mapColor(MapColor.METAL).noOcclusion().strength(0.5F).sound(SoundType.METAL)
                        .isRedstoneConductor((state, level, pos) -> false).forceSolidOn())
                .blockstate((ctx, prov) -> BlockModels.controlPipe(prov, ctx.get(), name))
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .lang(lang)
                .item()
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                        prov.modLoc("block/pipe/" + name + "_inventory")))
                .build()
                .register();
    }

    public static final BlockEntry<EssentiaPumpBlock> ESSENTIA_PUMP = REGISTRATE
            .block("essentia_pump", EssentiaPumpBlock::new)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion().strength(0.5F).sound(SoundType.METAL)
                    .isRedstoneConductor((state, level, pos) -> false).forceSolidOn())
            .blockstate((ctx, prov) -> BlockModels.pump(prov, ctx.get()))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .lang("Essentia Pump")
            .item()
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/essentia_pump")))
            .build()
            .register();

    public static final BlockEntry<TaintedGooBlock> TAINTED_GOO_GAS = taintedGoo(GooForm.GAS, "Tainted Goo Gas");
    public static final BlockEntry<TaintedGooBlock> TAINTED_GOO_LIQUID = taintedGoo(GooForm.LIQUID,
            "Tainted Goo");

    private static BlockEntry<TaintedGooBlock> taintedGoo(GooForm form, String lang) {
        boolean gas = form == GooForm.GAS;
        return REGISTRATE
                .block("tainted_goo_" + form.name().toLowerCase(Locale.ROOT), p -> new TaintedGooBlock(p, form))
                .properties(p -> p.mapColor(MapColor.COLOR_PURPLE).replaceable().noCollission().noOcclusion()
                        .noLootTable().strength(-1.0F, 100.0F).pushReaction(PushReaction.DESTROY).randomTicks()
                        .sound(SoundType.SLIME_BLOCK).isValidSpawn((state, level, pos, entity) -> false)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false))
                .addLayer(() -> RenderType::translucent)
                .blockstate((ctx, prov) -> prov.getVariantBuilder(ctx.get()).forAllStatesExcept(state -> {
                    int units = state.getValue(TaintedGooBlock.UNITS);
                    return ConfiguredModel.builder().modelFile(BlockModels.gooLayers(prov, ctx.getName(), units,
                            TaintedGooBlock.MAX_UNITS, gas,
                            prov.modLoc(gas ? "fluid/tainted_goo" : "fluid/tainted_goo_flowing"), gas ? 1 : 0.5F))
                            .build();
                }, TaintedGooBlock.SPREAD))
                .loot((loot, block) -> {})
                .lang(lang)
                .register();
    }

    public static final float[] LEAVES_DROPPING_CHANCE = new float[] { 0.05F, 0.0625F, 0.083333336F, 0.1F };

    @OnlyIn(Dist.CLIENT)
    public static BlockColor leavesBlockColor() {
        return (state, reader, pos, tintIndex) -> {
            if (reader != null && pos != null) {
                return BiomeColors.getAverageFoliageColor(reader, pos);
            }
            return FoliageColor.getDefaultColor();
        };
    }

    @OnlyIn(Dist.CLIENT)
    public static ItemColor leavesItemColor() {
        return (stack, tintIndex) -> FoliageColor.getDefaultColor();
    }

    public static final BlockEntry<RotatedPillarBlock> STRIPPED_GREATWOOD_LOG = REGISTRATE
            .block("stripped_greatwood_log", RotatedPillarBlock::new)
            .initialProperties(() -> Blocks.STRIPPED_SPRUCE_LOG)
            .lang("Stripped Greatwood Log")
            .blockstate((ctx, provider) -> provider.logBlock(ctx.get()))
            .tag(BlockTags.LOGS_THAT_BURN, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .tag(ItemTags.LOGS_THAT_BURN, CustomTags.GREATWOOD_LOGS, CustomTags.MAGICAL_LOGS)
            .build()
            .register();

    public static final BlockEntry<ArcanaLogBlock> GREATWOOD_LOG = REGISTRATE
            .block("greatwood_log", (props) -> new ArcanaLogBlock(props, () -> ArcanaBlocks.STRIPPED_GREATWOOD_LOG))
            .properties(p -> p.strength(2.0F).sound(SoundType.WOOD))
            .defaultLoot()
            .lang("Greatwood Log")
            .tag(BlockTags.LOGS_THAT_BURN, BlockTags.OVERWORLD_NATURAL_LOGS)
            .blockstate((ctx, provider) -> provider.logBlock(ctx.get()))
            .item()
            .tag(ItemTags.LOGS_THAT_BURN, CustomTags.GREATWOOD_LOGS, CustomTags.MAGICAL_LOGS)
            .build()
            .register();

    // TODO: update tree grower
    public static final BlockEntry<SaplingBlock> GREATWOOD_SAPLING = REGISTRATE
            .block("greatwood_sapling", properties -> new SaplingBlock(new OakTreeGrower(), properties))
            .initialProperties(() -> Blocks.OAK_SAPLING)
            .lang("Greatwood Sapling")
            .blockstate(BlockModels::createCrossBlockState)
            .addLayer(() -> RenderType::cutout)
            .tag(BlockTags.SAPLINGS)
            .item()
            .model(BlockModels::treeSaplingModel)
            .tag(ItemTags.SAPLINGS)
            .build()
            .register();

    public static final BlockEntry<LeavesBlock> GREATWOOD_LEAVES = REGISTRATE
            .block("greatwood_leaves", LeavesBlock::new)
            .initialProperties(() -> Blocks.OAK_LEAVES)
            .lang("Greatwood Leaves")
            .blockstate((ctx, prov) -> {
                prov.simpleBlock(ctx.get(), prov.models().leaves(ctx.getName(), prov.blockTexture(ctx.get())));
            })
            .loot((table, block) -> table.add(block,
                    table.createLeavesDrops(block, ArcanaBlocks.GREATWOOD_SAPLING.get(), LEAVES_DROPPING_CHANCE)))
            .tag(BlockTags.LEAVES, BlockTags.MINEABLE_WITH_HOE)
            .color(() -> ArcanaBlocks::leavesBlockColor)
            .item()
            .color(() -> ArcanaBlocks::leavesItemColor)
            .tag(ItemTags.LEAVES)
            .build()
            .register();
    public static final BlockEntry<RotatedPillarBlock> STRIPPED_GREATWOOD_WOOD = REGISTRATE
            .block("stripped_greatwood_wood", RotatedPillarBlock::new)
            .initialProperties(() -> Blocks.STRIPPED_SPRUCE_WOOD)
            .lang("Stripped Greatwood Wood")
            .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(), provider.blockTexture(ctx.get()),
                    provider.blockTexture(ctx.get())))
            .tag(BlockTags.LOGS_THAT_BURN, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .tag(ItemTags.LOGS_THAT_BURN, CustomTags.GREATWOOD_LOGS, CustomTags.MAGICAL_LOGS)
            .build()
            .register();
    public static final BlockEntry<ArcanaWoodBlock> GREATWOOD_WOOD = REGISTRATE
            .block("greatwood_wood", (props) -> new ArcanaWoodBlock(props, () -> STRIPPED_GREATWOOD_WOOD))
            .initialProperties(() -> Blocks.SPRUCE_WOOD)
            .lang("Greatwood Wood")
            .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(),
                    provider.blockTexture(ArcanaBlocks.GREATWOOD_LOG.get()),
                    provider.blockTexture(ArcanaBlocks.GREATWOOD_LOG.get())))
            .tag(BlockTags.LOGS_THAT_BURN, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .tag(ItemTags.LOGS_THAT_BURN, CustomTags.GREATWOOD_LOGS, CustomTags.MAGICAL_LOGS)
            .build()
            .register();
    public static final BlockEntry<Block> GREATWOOD_PLANK = REGISTRATE
            .block("greatwood_planks", Block::new)
            .initialProperties(() -> Blocks.SPRUCE_PLANKS)
            .lang("Greatwood Planks")
            .tag(BlockTags.PLANKS, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .tag(ItemTags.PLANKS)
            .build()
            .register();

    public static final BlockSetType GREATWOOD_SET = BlockSetType
            .register(new BlockSetType(Constants.resource("greatwood").toString()));
    public static final WoodType GREATWOOD_TYPE = WoodType
            .register(new WoodType(Constants.resource("greatwood").toString(), GREATWOOD_SET));

    public static final BlockEntry<ArcanaStandingSignBlock> GREATWOOD_SIGN = REGISTRATE
            .block("greatwood_sign", (props) -> new ArcanaStandingSignBlock(props, GREATWOOD_TYPE))
            .initialProperties(() -> Blocks.SPRUCE_SIGN)
            .lang("Greatwood Sign")
            .blockstate((ctx, prov) -> prov.signBlock(ctx.get(), ArcanaBlocks.GREATWOOD_WALL_SIGN.get(),
                    prov.blockTexture(ArcanaBlocks.GREATWOOD_PLANK.get())))
            .tag(BlockTags.STANDING_SIGNS, BlockTags.MINEABLE_WITH_AXE)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .item((b, p) -> new SignItem(p, b, ArcanaBlocks.GREATWOOD_WALL_SIGN.get()))
            .defaultModel()
            .tag(ItemTags.SIGNS)
            .build()
            .register();

    public static final BlockEntry<ArcanaWallSignBlock> GREATWOOD_WALL_SIGN = REGISTRATE
            .block("greatwood_wall_sign", (props) -> new ArcanaWallSignBlock(props, GREATWOOD_TYPE))
            .initialProperties(() -> Blocks.SPRUCE_WALL_SIGN)
            .lang("Greatwood Wall Sign")
            .setData(ProviderType.BLOCKSTATE, NonNullBiConsumer.noop())
            .tag(BlockTags.WALL_SIGNS, BlockTags.MINEABLE_WITH_AXE)
            .loot((table, block) -> table.dropOther(block, GREATWOOD_SIGN.asItem()))
            .register();

    public static final BlockEntry<TrapDoorBlock> GREATWOOD_TRAPDOOR = REGISTRATE
            .block("greatwood_trapdoor", (props) -> new TrapDoorBlock(props, GREATWOOD_SET))
            .initialProperties(() -> Blocks.SPRUCE_TRAPDOOR)
            .lang("Greatwood Trapdoor")
            .addLayer(() -> RenderType::cutout)
            .blockstate((ctx, prov) -> prov.trapdoorBlock(ctx.get(), prov.blockTexture(ctx.get()), true))
            .tag(BlockTags.WOODEN_TRAPDOORS, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .model((ctx, prov) -> prov.trapdoorOrientableBottom(ctx.getName(), ctx.getId().withPrefix("block/")))
            .tag(ItemTags.WOODEN_TRAPDOORS)
            .build()
            .register();

    public static final BlockEntry<DoorBlock> GREATWOOD_DOOR = REGISTRATE
            .block("greatwood_door", (props) -> new DoorBlock(props, GREATWOOD_SET))
            .initialProperties(() -> Blocks.SPRUCE_DOOR)
            .lang("Greatwood Door")
            .loot((table, block) -> table.add(block, table.createDoorTable(block)))
            .addLayer(() -> RenderType::cutout)
            .blockstate((ctx, prov) -> prov.doorBlock(ctx.getEntry(), Constants.resource("block/greatwood_door_bottom"),
                    Constants.resource("block/greatwood_door_top")))
            .tag(BlockTags.WOODEN_DOORS, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .model((ctx, prov) -> prov.generated(ctx))
            .tag(ItemTags.WOODEN_DOORS)
            .build()
            .register();

    public static void init() {}
}

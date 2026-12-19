package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.block.TableBlock;
import io.pengudev.arcana.common.block.TablePart;

import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;

import com.tterrag.registrate.util.entry.BlockEntry;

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

    public static void init() {}
}

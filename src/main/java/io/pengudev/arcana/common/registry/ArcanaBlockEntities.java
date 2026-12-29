package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.client.render.AspectCrystallizerRenderer;
import io.pengudev.arcana.client.render.AuraNodeRenderer;
import io.pengudev.arcana.client.render.JarRenderer;
import io.pengudev.arcana.client.render.WindowPipeRenderer;
import io.pengudev.arcana.common.blockentity.AdvancedEssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.blockentity.ArcanaSignBlockEntity;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;
import io.pengudev.arcana.common.blockentity.AthanorBlockEntity;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaConduitBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPumpBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaValveBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaWindowPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;

import net.minecraft.client.renderer.blockentity.SignRenderer;

import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaBlockEntities {

    public static final BlockEntityEntry<ResearchTableBlockEntity> RESEARCH_TABLE = REGISTRATE
            .<ResearchTableBlockEntity>blockEntity("research_table", ResearchTableBlockEntity::new)
            .validBlock(ArcanaBlocks.RESEARCH_TABLE)
            .register();

    public static final BlockEntityEntry<ArcaneCraftingTableBlockEntity> ARCANE_CRAFTING_TABLE = REGISTRATE
            .<ArcaneCraftingTableBlockEntity>blockEntity("arcane_crafting_table",
                    ArcaneCraftingTableBlockEntity::new)
            .validBlock(ArcanaBlocks.ARCANE_CRAFTING_TABLE)
            .register();

    public static final BlockEntityEntry<CrucibleBlockEntity> CRUCIBLE = REGISTRATE
            .<CrucibleBlockEntity>blockEntity("crucible", CrucibleBlockEntity::new)
            .validBlock(ArcanaBlocks.CRUCIBLE)
            .register();

    public static final BlockEntityEntry<AlembicBlockEntity> ALEMBIC = REGISTRATE
            .<AlembicBlockEntity>blockEntity("alembic", AlembicBlockEntity::new)
            .validBlock(ArcanaBlocks.ALEMBIC)
            .register();

    public static final BlockEntityEntry<AspectCrystallizerBlockEntity> ASPECT_CRYSTALLIZER = REGISTRATE
            .<AspectCrystallizerBlockEntity>blockEntity("aspect_crystallizer", AspectCrystallizerBlockEntity::new)
            .validBlock(ArcanaBlocks.ASPECT_CRYSTALLIZER)
            .renderer(() -> AspectCrystallizerRenderer::new)
            .register();

    public static final BlockEntityEntry<AthanorBlockEntity> ATHANOR = REGISTRATE
            .<AthanorBlockEntity>blockEntity("athanor", AthanorBlockEntity::new)
            .validBlock(ArcanaBlocks.ATHANOR)
            .register();

    public static final BlockEntityEntry<JarBlockEntity> JAR = REGISTRATE
            .<JarBlockEntity>blockEntity("jar", JarBlockEntity::new)
            .validBlocks(ArcanaBlocks.JAR, ArcanaBlocks.PRESSURE_JAR, ArcanaBlocks.SECURE_JAR, ArcanaBlocks.VACUUM_JAR,
                    ArcanaBlocks.VOID_JAR, ArcanaBlocks.CREATIVE_JAR)
            .renderer(() -> JarRenderer::new)
            .register();

    public static final BlockEntityEntry<EssentiaPipeBlockEntity> ESSENTIA_PIPE = REGISTRATE
            .<EssentiaPipeBlockEntity>blockEntity("essentia_pipe", EssentiaPipeBlockEntity::new)
            .validBlock(ArcanaBlocks.ESSENTIA_PIPE)
            .register();

    public static final BlockEntityEntry<EssentiaPumpBlockEntity> ESSENTIA_PUMP = REGISTRATE
            .<EssentiaPumpBlockEntity>blockEntity("essentia_pump", EssentiaPumpBlockEntity::new)
            .validBlock(ArcanaBlocks.ESSENTIA_PUMP)
            .register();

    public static final BlockEntityEntry<EssentiaWindowPipeBlockEntity> ESSENTIA_WINDOW_PIPE = REGISTRATE
            .<EssentiaWindowPipeBlockEntity>blockEntity("essentia_window_pipe", EssentiaWindowPipeBlockEntity::new)
            .validBlock(ArcanaBlocks.ESSENTIA_WINDOW_PIPE)
            .renderer(() -> WindowPipeRenderer::new)
            .register();

    public static final BlockEntityEntry<EssentiaValveBlockEntity> ESSENTIA_VALVE = REGISTRATE
            .<EssentiaValveBlockEntity>blockEntity("essentia_valve", EssentiaValveBlockEntity::new)
            .validBlock(ArcanaBlocks.ESSENTIA_VALVE)
            .register();

    public static final BlockEntityEntry<EssentiaConduitBlockEntity> ESSENTIA_CONDUIT = REGISTRATE
            .<EssentiaConduitBlockEntity>blockEntity("essentia_conduit", EssentiaConduitBlockEntity::new)
            .validBlock(ArcanaBlocks.ESSENTIA_CONDUIT)
            .register();

    public static final BlockEntityEntry<AdvancedEssentiaPipeBlockEntity> ADVANCED_ESSENTIA_PIPE = REGISTRATE
            .<AdvancedEssentiaPipeBlockEntity>blockEntity("advanced_essentia_pipe",
                    AdvancedEssentiaPipeBlockEntity::new)
            .validBlock(ArcanaBlocks.ADVANCED_ESSENTIA_PIPE)
            .register();

    public static final BlockEntityEntry<AuraNodeBlockEntity> AURA_NODE = REGISTRATE
            .<AuraNodeBlockEntity>blockEntity("aura_node", AuraNodeBlockEntity::new)
            .validBlock(ArcanaBlocks.AURA_NODE)
            .renderer(() -> AuraNodeRenderer::new)
            .register();

    public static final BlockEntityEntry<ArcanaSignBlockEntity> SIGN = REGISTRATE
            .<ArcanaSignBlockEntity>blockEntity("sign", (type, pos, state) -> new ArcanaSignBlockEntity(pos, state))
            .validBlocks(ArcanaBlocks.GREATWOOD_SIGN, ArcanaBlocks.GREATWOOD_WALL_SIGN)
            .renderer(() -> SignRenderer::new)
            .register();

    public static void init() {}
}

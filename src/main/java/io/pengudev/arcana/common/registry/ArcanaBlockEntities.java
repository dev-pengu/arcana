package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.client.render.AuraNodeRenderer;
import io.pengudev.arcana.client.render.JarRenderer;
import io.pengudev.arcana.common.blockentity.ArcanaSignBlockEntity;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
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

    public static final BlockEntityEntry<JarBlockEntity> JAR = REGISTRATE
            .<JarBlockEntity>blockEntity("jar", JarBlockEntity::new)
            .validBlocks(ArcanaBlocks.JAR, ArcanaBlocks.PRESSURE_JAR, ArcanaBlocks.SECURE_JAR, ArcanaBlocks.VACUUM_JAR,
                    ArcanaBlocks.VOID_JAR)
            .renderer(() -> JarRenderer::new)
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

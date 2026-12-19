package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;

import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaBlockEntities {

    public static final BlockEntityEntry<ResearchTableBlockEntity> RESEARCH_TABLE = REGISTRATE
            .<ResearchTableBlockEntity>blockEntity("research_table", ResearchTableBlockEntity::new)
            .validBlock(ArcanaBlocks.RESEARCH_TABLE)
            .register();

    public static void init() {}
}

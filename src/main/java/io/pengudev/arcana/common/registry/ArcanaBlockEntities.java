package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.blockentity.ArcanaSignBlockEntity;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;

import net.minecraft.client.renderer.blockentity.SignRenderer;

import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaBlockEntities {

    public static final BlockEntityEntry<ResearchTableBlockEntity> RESEARCH_TABLE = REGISTRATE
            .<ResearchTableBlockEntity>blockEntity("research_table", ResearchTableBlockEntity::new)
            .validBlock(ArcanaBlocks.RESEARCH_TABLE)
            .register();

    public static final BlockEntityEntry<ArcanaSignBlockEntity> SIGN = REGISTRATE
            .<ArcanaSignBlockEntity>blockEntity("sign", (type, pos, state) -> new ArcanaSignBlockEntity(pos, state))
            .validBlocks(ArcanaBlocks.GREATWOOD_SIGN, ArcanaBlocks.GREATWOOD_WALL_SIGN)
            .renderer(() -> SignRenderer::new)
            .register();

    public static void init() {}
}

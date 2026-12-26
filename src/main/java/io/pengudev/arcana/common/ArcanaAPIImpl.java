package io.pengudev.arcana.common;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.alchemy.AlchemyApiImpl;
import io.pengudev.arcana.common.aspect.AspectApiImpl;
import io.pengudev.arcana.common.corruption.CorruptionApiImpl;
import io.pengudev.arcana.common.multiblock.MultiblockApiImpl;
import io.pengudev.arcana.common.node.NodeApiImpl;
import io.pengudev.arcana.common.research.KnowledgeApiImpl;
import io.pengudev.arcana.common.research.ResearchApiImpl;
import io.pengudev.arcana.common.research.ResearchPointsApiImpl;
import io.pengudev.arcana.common.research.ScanApiImpl;
import io.pengudev.arcana.common.wand.WandApiImpl;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.internal.ArcanaAPIHolder;
import io.pengudev.arcana.module.AlchemyAPI;
import io.pengudev.arcana.module.AspectAPI;
import io.pengudev.arcana.module.CorruptionAPI;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.module.MultiblockAPI;
import io.pengudev.arcana.module.NodeAPI;
import io.pengudev.arcana.module.ResearchAPI;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.module.WandAPI;

import net.minecraftforge.fml.ModList;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;

/** The mod's implementation of the public addon API. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaAPIImpl implements ArcanaAPI {

    public static void install() {
        ArcanaAPIHolder.install(new ArcanaAPIImpl());
    }

    @Override
    public String getModVersion() {
        return ModList.get().getModContainerById(Constants.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    @Override
    public <T> T configModule(Class<T> configModule) {
        return ConfigModules.get(configModule);
    }

    @Override
    public Map<Class<?>, Object> config() {
        return ConfigModules.all();
    }

    @Override
    public AspectAPI aspect() {
        return AspectApiImpl.INSTANCE;
    }

    @Override
    public KnowledgeAPI knowledge() {
        return KnowledgeApiImpl.INSTANCE;
    }

    @Override
    public ResearchAPI research() {
        return ResearchApiImpl.INSTANCE;
    }

    @Override
    public ResearchPointsAPI researchPoints() {
        return ResearchPointsApiImpl.INSTANCE;
    }

    @Override
    public ScanAPI scanning() {
        return ScanApiImpl.INSTANCE;
    }

    @Override
    public MultiblockAPI multiblocks() {
        return MultiblockApiImpl.INSTANCE;
    }

    @Override
    public CorruptionAPI corruption() {
        return CorruptionApiImpl.INSTANCE;
    }

    @Override
    public WandAPI wand() {
        return WandApiImpl.INSTANCE;
    }

    @Override
    public NodeAPI node() {
        return NodeApiImpl.INSTANCE;
    }

    @Override
    public AlchemyAPI alchemy() {
        return AlchemyApiImpl.INSTANCE;
    }
}

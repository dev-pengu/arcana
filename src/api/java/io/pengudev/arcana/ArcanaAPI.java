package io.pengudev.arcana;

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

import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * Entry point of the Arcana addon API
 * <p>
 * Get the instance
 */
@ApiStatus.NonExtendable
public interface ArcanaAPI {

    /**
     * Mod id of Arcana
     */
    String MOD_ID = "arcana";

    /**
     * Returns the API instance
     * 
     * @throws IllegalStateException if Arcana hasn't been constructed yet (or isn't installed)
     */
    static ArcanaAPI get() {
        return ArcanaAPIHolder.get();
    }

    /** Version of the installed Arcana mod, e.g. {@code "0.0.1"} */
    String getModVersion();

    /**
     * Get a loaded config module by module class
     *
     * @param configModule The type of module to fetch
     * @return the loaded config module
     */
    <T> T configModule(Class<T> configModule);

    /**
     * Fetches the entire loaded config map keyed by module class.
     *
     * @return the loaded config map keyed by module class
     */
    Map<Class<?>, Object> config();

    // -----------------------------------------------------------------
    // API Modules
    // -----------------------------------------------------------------

    AspectAPI aspect();

    KnowledgeAPI knowledge();

    ResearchAPI research();

    ResearchPointsAPI researchPoints();

    ScanAPI scanning();

    MultiblockAPI multiblocks();

    CorruptionAPI corruption();

    WandAPI wand();

    NodeAPI node();

    AlchemyAPI alchemy();
}

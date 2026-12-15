package io.pengudev.arcana.config.module;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.integration.ModIntegration;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_integration",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/integration")
public class IntegrationConfig {

    @Configurable
    @Configurable.Comment({
            "Integrate with Applied Energistics 2"
    })
    public boolean enableAppliedEnergistics = true;

    /** Whether the integration with the mod (by id) is turned on. Integrations without an option always are. */
    public boolean isEnabled(ModIntegration integration) {
        return switch (integration) {
            case AE2 -> enableAppliedEnergistics;
            default -> true;
        };
    }
}

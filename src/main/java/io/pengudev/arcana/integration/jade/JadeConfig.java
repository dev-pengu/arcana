package io.pengudev.arcana.integration.jade;

import io.pengudev.arcana.Constants;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Locale;

/**
 * The ids of the Jade settings and their text. No Jade classes, so datagen can read it without Jade
 * present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class JadeConfig {

    public static final ResourceLocation TAINTED_GOO = Constants.resource("tainted_goo");
    public static final ResourceLocation TABLE_CONTENTS = Constants.resource("table_contents");
    public static final ResourceLocation CRUCIBLE_WATER = Constants.resource("crucible_water");

    /** The names of the settings in Jade's config screen. */
    public static final String[][] ENGLISH = {
            { key(TAINTED_GOO), "Tainted Goo" },
            { key(TABLE_CONTENTS), "Table Contents" },
    };

    private static String key(ResourceLocation id) {
        return String.format(Locale.ROOT, "config.jade.plugin_%s.%s", id.getNamespace(), id.getPath());
    }
}

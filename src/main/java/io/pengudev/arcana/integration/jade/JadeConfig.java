package io.pengudev.arcana.integration.jade;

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

    /** The names of the settings in Jade's config screen. */
    public static final String[][] ENGLISH = {};

    private static String key(ResourceLocation id) {
        return String.format(Locale.ROOT, "config.jade.plugin_%s.%s", id.getNamespace(), id.getPath());
    }
}

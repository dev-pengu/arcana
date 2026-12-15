package io.pengudev.arcana.internal;

import io.pengudev.arcana.ArcanaAPI;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.ApiStatus;

/**
 * Holds the implementation of {@link io.pengudev.arcana.ArcanaAPI}, which Arcana installs during its
 * mod constructor. Addons use {@link ArcanaAPI#get()} instead.
 */
@ApiStatus.Internal
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaAPIHolder {

    private static volatile ArcanaAPI instance;

    public static ArcanaAPI get() {
        ArcanaAPI api = instance;
        if (api == null) {
            throw new IllegalStateException("The Arcana API was accessed before Arcana was constructed. " +
                    "Declare a dependency on '" + ArcanaAPI.MOD_ID + "' with ordering=\"AFTER\" in your mods.toml.");
        }
        return api;
    }

    public static synchronized void install(ArcanaAPI api) {
        if (instance != null) {
            throw new IllegalStateException("The Arcana API is already installed");
        }
        instance = api;
    }
}

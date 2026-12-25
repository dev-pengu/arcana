package io.pengudev.arcana.config;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.Constants;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.ModFileScanData;

import dev.toma.configuration.Configuration;
import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.ConfigHolder;
import dev.toma.configuration.config.format.ConfigFormats;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.objectweb.asm.Type;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Finds and registers every config module in this mod.
 * <p>
 * A config module is any class in this mod annotated with {@link Config}. Give it
 * {@code id = Constants.MOD_ID + "_<name>"} and {@code group = Constants.MOD_ID} so it shows up
 * under this mod's config screen. Each module is saved to its own file and doesn't need to be listed anywhere.
 * Read values with {@code ConfigModules.get(MyConfig.class)}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConfigModules {

    private static final Type CONFIG_ANNOTATION = Type.getType(Config.class);
    private static final Map<Class<?>, Object> INSTANCES = new LinkedHashMap<>();
    private static final Map<Class<?>, ConfigHolder<?>> HOLDERS = new LinkedHashMap<>();
    private static boolean registered = false;

    /**
     * Registers all config modules. Must be called from the mod constructor, before FMLClientSetupEvent,
     * because that's when the Configuration library builds the config screens.
     */
    public static synchronized void registerAll() {
        if (registered) {
            return;
        }
        registered = true;

        ModList.get().getModFileById(Constants.MOD_ID).getFile().getScanResult()
                .getAnnotations().stream()
                .filter(annotation -> CONFIG_ANNOTATION.equals(annotation.annotationType()))
                .map(ModFileScanData.AnnotationData::clazz)
                .map(Type::getClassName)
                .distinct()
                .sorted() // deterministic order in the config group screen
                .forEach(ConfigModules::register);

        ArcanaMod.log().info("Registered {} config module(s)", INSTANCES.size());
    }

    private static void register(String className) {
        Class<?> configClass;
        try {
            configClass = Class.forName(className, true, ConfigModules.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Config module class not found: " + className, e);
        }
        ConfigHolder<?> holder = Configuration.registerConfig(configClass, ConfigFormats.yaml());
        INSTANCES.put(configClass, holder.getConfigInstance());
        HOLDERS.put(configClass, holder);
    }

    /**
     * Returns the live instance of a config module. The library updates its fields in place whenever the file
     * is reloaded or synced from the server.
     */
    public static <T> T get(Class<T> configClass) {
        Object instance = INSTANCES.get(configClass);
        if (instance == null) {
            throw new IllegalStateException("Config module " + configClass.getName() +
                    " is not registered. Is it annotated with @Config, and has ConfigModules.registerAll() run?");
        }
        return configClass.cast(instance);
    }

    /**
     * Runs {@code listener} each time the module's file changes on disk, by hand or from the config screen. It
     * runs on the library's file watching thread, after the module's fields are updated: hand anything that
     * touches the game to its thread.
     */
    @SuppressWarnings("unchecked")
    public static <T> void onReload(Class<T> configClass, Runnable listener) {
        ConfigHolder<T> holder = (ConfigHolder<T>) HOLDERS.get(configClass);
        if (holder == null) {
            throw new IllegalStateException("Config module " + configClass.getName() + " is not registered");
        }
        holder.addFileRefreshListener(refreshed -> listener.run());
    }

    /** All registered config modules, keyed by class. */
    public static Map<Class<?>, Object> all() {
        return Collections.unmodifiableMap(INSTANCES);
    }
}

package io.pengudev.arcana.common.recipe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.integration.ModIntegration;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomTags {

    // ---------------------------------------------------------------------
    // Item Tags
    // ---------------------------------------------------------------------
    public static final TagKey<Item> MAGICAL_LOGS = createModItemTag("magical_logs");
    public static final TagKey<Item> GREATWOOD_LOGS = createModItemTag("greatwood_logs");
    public static final TagKey<Item> ASPECT_CRYSTALS = createModItemTag("aspect_crystals");
    public static final TagKey<Item> PUMP_EFFICIENCY_UPGRADES = createModItemTag("pump_upgrades/efficiency");
    public static final List<TagKey<Item>> PUMP_EFFICIENCY_LEVELS = List.of(
            createModItemTag("pump_upgrades/efficiency/level_1"),
            createModItemTag("pump_upgrades/efficiency/level_2"),
            createModItemTag("pump_upgrades/efficiency/level_3"));
    public static final TagKey<Item> PUMP_SPEED_UPGRADES = createModItemTag("pump_upgrades/speed");
    public static final List<TagKey<Item>> PUMP_SPEED_LEVELS = List.of(
            createModItemTag("pump_upgrades/speed/level_1"),
            createModItemTag("pump_upgrades/speed/level_2"));

    // Integrations
    public static final TagKey<Item> CURIOS_HEAD = createModIntegrationItemTag(ModIntegration.CURIOS, "head");
    public static final TagKey<Item> CURIOS_MONOCLE = createModIntegrationItemTag(ModIntegration.CURIOS, "monocle");

    // ---------------------------------------------------------------------
    // Block Tags
    // ---------------------------------------------------------------------
    public static final TagKey<Block> UNWRENCHABLE = createModBlockTag("unwrenchable");
    public static final TagKey<Block> HUNGRY_NODE_IMMUNE = createModBlockTag("hungry_node_immune");
    public static final TagKey<Block> NODE_REPLACEABLE = createModBlockTag("node_replaceable");
    public static final TagKey<Block> CRUCIBLE_HEAT_SOURCES = createModBlockTag("crucible_heat_sources");

    // ---------------------------------------------------------------------
    // Biome Tags
    // ---------------------------------------------------------------------
    public static final TagKey<Biome> TAINTED_LANDS = createModBiomeTag("tainted_lands");

    public static <T> TagKey<T> optionalTag(Registry<T> registry, ResourceLocation id) {
        return TagKey.create(registry.key(), id);
    }

    public static <T> TagKey<T> optionalTag(ResourceKey<? extends Registry<T>> registryKey, ResourceLocation id) {
        return TagKey.create(registryKey, id);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return optional tag #forge:path or #minecraft:path
     */
    public static <T> TagKey<T> createTag(Registry<T> registry, String path, boolean vanilla) {
        if (vanilla) return optionalTag(registry, Constants.resource("minecraft", path));
        return optionalTag(registry, Constants.resource("forge", path));
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return optional tag #forge:path or #minecraft:path
     */
    public static <T> TagKey<T> createTag(ResourceKey<? extends Registry<T>> registryKey, String path,
                                          boolean vanilla) {
        if (vanilla) return optionalTag(registryKey, Constants.resource("minecraft", path));
        return optionalTag(registryKey, Constants.resource("forge", path));
    }

    /**
     * Generates tag under the mod's namespace
     *
     * @return #arcana:path
     */
    public static <T> TagKey<T> createModTag(Registry<T> registry, String path) {
        return optionalTag(registry, Constants.resource(path));
    }

    /**
     * Generates tag under the mod's namespace
     *
     * @return #arcana:path
     */
    public static <T> TagKey<T> createModTag(ResourceKey<? extends Registry<T>> registryKey, String path) {
        return TagKey.create(registryKey, Constants.resource(path));
    }

    /**
     * Generates block tag under Forge namespace
     *
     * @return Block tag #forge:path
     */
    public static TagKey<Block> createBlockTag(String path) {
        return createTag(BuiltInRegistries.BLOCK, path, false);
    }

    /**
     * Generates block tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return Block tag #forge:path or #minecraft:path
     */
    public static TagKey<Block> createBlockTag(String path, boolean vanilla) {
        return createTag(BuiltInRegistries.BLOCK, path, vanilla);
    }

    public static TagKey<Block> createModBlockTag(String path) {
        return createModTag(BuiltInRegistries.BLOCK, path);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @return Tag #forge:path
     */
    public static TagKey<Item> createItemTag(String path) {
        return createTag(BuiltInRegistries.ITEM, path, false);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return Tag #forge:path or #minecraft:path
     */
    public static TagKey<Item> createItemTag(String path, boolean vanilla) {
        return createTag(BuiltInRegistries.ITEM, path, vanilla);
    }

    /**
     * Generates item tag under the mod's namespace
     *
     * @return Item tag #arcana:path
     */
    public static TagKey<Item> createModItemTag(String path) {
        return createModTag(BuiltInRegistries.ITEM, path);
    }

    public static TagKey<Item> createModIntegrationItemTag(ModIntegration mod, String path) {
        return optionalTag(BuiltInRegistries.ITEM, Constants.resource(mod.getModId(), path));
    }

    /**
     * Generates fluid tag under Forge namespace
     *
     * @return Fluid tag #forge:path
     */
    public static TagKey<Fluid> createFluidTag(String path) {
        return createTag(BuiltInRegistries.FLUID, path, false);
    }

    /**
     * Generates fluid tag under the mod's namespace
     *
     * @return Fluid tag #arcana:path
     */
    public static TagKey<Fluid> createModFluidTag(String path) {
        return createModTag(BuiltInRegistries.FLUID, path);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return Tag #forge:path or #minecraft:path
     */
    public static TagKey<Biome> createBiomeTag(String path, boolean vanilla) {
        return createTag(Registries.BIOME, path, vanilla);
    }

    /**
     * Generates biome tag under the mod's namespace
     *
     * @return Biome tag #arcana:path
     */
    public static TagKey<Biome> createModBiomeTag(String path) {
        return createModTag(Registries.BIOME, path);
    }
}

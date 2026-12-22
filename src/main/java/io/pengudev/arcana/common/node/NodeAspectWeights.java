package io.pengudev.arcana.common.node;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.aspect.AspectFiles;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.biome.Biome;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Loads the {@code arcana/node_aspects} datapack files. See {@link
 * io.pengudev.arcana.module.NodeAPI} for the format. Weights can be negative, to make an aspect
 * less likely in a biome or type; an aspect whose total is 0 or less can't be picked.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class NodeAspectWeights
                               extends SimplePreparableReloadListener<Map<ResourceLocation, List<JsonElement>>> {

    public static final String DIRECTORY = "arcana/node_aspects";
    private static final FileToIdConverter FILES = FileToIdConverter.json(DIRECTORY);

    private record BiomeWeights(
                                String key, Predicate<Holder<Biome>> matches, Map<Aspect, Integer> weights) {}

    private static Map<Aspect, Integer> base = Map.of();
    private static List<BiomeWeights> biomes = List.of();
    private static Map<ResourceLocation, Map<Aspect, Integer>> types = Map.of();

    public static Map<Aspect, Integer> weights(Holder<Biome> biome, NodeType type) {
        Map<Aspect, Integer> total = new LinkedHashMap<>(base);
        for (BiomeWeights entry : biomes) {
            if (entry.matches().test(biome)) {
                entry.weights().forEach((aspect, weight) -> total.merge(aspect, weight, Integer::sum));
            }
        }
        types
                .getOrDefault(type.id(), Map.of())
                .forEach((aspect, weight) -> total.merge(aspect, weight, Integer::sum));
        total.values().removeIf(weight -> weight <= 0);
        return total;
    }

    @Override
    protected Map<ResourceLocation, List<JsonElement>> prepare(
                                                               ResourceManager manager, ProfilerFiller profiler) {
        return AspectFiles.read(manager, FILES, "node aspect");
    }

    @Override
    protected void apply(
                         Map<ResourceLocation, List<JsonElement>> files,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<Aspect, Integer> newBase = new LinkedHashMap<>();
        Map<String, Map<Aspect, Integer>> newBiomes = new LinkedHashMap<>();
        Map<ResourceLocation, Map<Aspect, Integer>> newTypes = new LinkedHashMap<>();
        files.forEach(
                (id, layers) -> {
                    Map<Aspect, Integer> fileBase = new LinkedHashMap<>();
                    Map<String, Map<Aspect, Integer>> fileBiomes = new LinkedHashMap<>();
                    Map<ResourceLocation, Map<Aspect, Integer>> fileTypes = new LinkedHashMap<>();
                    for (JsonElement layer : layers) {
                        NodeAspectFile file = NodeAspectFile.CODEC
                                .parse(JsonOps.INSTANCE, layer)
                                .resultOrPartial(
                                        error -> ArcanaMod.log().error("Invalid node aspect file {}: {}", id, error))
                                .orElse(null);
                        if (file == null) {
                            continue;
                        }
                        if (file.replace()) {
                            fileBase.clear();
                            fileBiomes.clear();
                            fileTypes.clear();
                        }
                        fileBase.putAll(file.base());
                        fileBiomes.putAll(file.biomes());
                        fileTypes.putAll(file.types());
                    }
                    fileBase.forEach((aspect, weight) -> newBase.merge(aspect, weight, Integer::sum));
                    fileBiomes.forEach(
                            (key, weights) -> add(newBiomes.computeIfAbsent(key, k -> new LinkedHashMap<>()), weights));
                    fileTypes.forEach(
                            (type, weights) -> add(newTypes.computeIfAbsent(type, k -> new LinkedHashMap<>()),
                                    weights));
                });
        List<BiomeWeights> parsed = new ArrayList<>();
        newBiomes.forEach(
                (key, weights) -> {
                    Predicate<Holder<Biome>> matches = matcher(key);
                    if (matches != null) {
                        parsed.add(new BiomeWeights(key, matches, Map.copyOf(weights)));
                    }
                });
        base = Map.copyOf(newBase);
        biomes = List.copyOf(parsed);
        types = Map.copyOf(newTypes);
        ArcanaMod.log()
                .info(
                        "Loaded node aspect weights: {} base, {} biome and {} type entries",
                        base.size(),
                        biomes.size(),
                        types.size());
    }

    private static void add(Map<Aspect, Integer> into, Map<Aspect, Integer> weights) {
        weights.forEach((aspect, weight) -> into.merge(aspect, weight, Integer::sum));
    }

    private static Predicate<Holder<Biome>> matcher(String key) {
        boolean tag = key.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? key.substring(1) : key);
        if (id == null) {
            ArcanaMod.log().error("Invalid biome key in node aspect files: {}", key);
            return null;
        }
        if (tag) {
            TagKey<Biome> tagKey = TagKey.create(Registries.BIOME, id);
            return biome -> biome.is(tagKey);
        }
        return biome -> biome.is(id);
    }
}

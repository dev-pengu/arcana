package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaMod;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Reads the knowledge, research tab and research entry datapack files when a world loads and on
 * {@code /reload}:
 * <ul>
 * <li>{@code data/<namespace>/arcana/knowledge/<path>.json}, see {@link KnowledgeImpl}
 * <li>{@code data/<namespace>/arcana/research_tabs/<path>.json}, see {@link TabImpl}
 * <li>{@code data/<namespace>/arcana/research_entries/<path>.json}, see {@link ResearchEntryImpl}
 * </ul>
 * A file's id is {@code <namespace>:<path>}. If several datapacks have the same file, the
 * highest-priority one replaces the others completely.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ResearchDataLoader extends SimplePreparableReloadListener<ResearchDataLoader.Files> {

    public static final String KNOWLEDGE_DIRECTORY = "arcana/knowledge";
    public static final String TAB_DIRECTORY = "arcana/research_tabs";
    public static final String ENTRY_DIRECTORY = "arcana/research_entries";

    /** The raw contents of every file, by id. */
    public record Files(Map<ResourceLocation, JsonElement> knowledge, Map<ResourceLocation, JsonElement> tabs,
                        Map<ResourceLocation, JsonElement> entries) {}

    /** Reads the files. Runs off the main thread. */
    @Override
    protected Files prepare(ResourceManager manager, ProfilerFiller profiler) {
        return new Files(readAll(manager, KNOWLEDGE_DIRECTORY), readAll(manager, TAB_DIRECTORY),
                readAll(manager, ENTRY_DIRECTORY));
    }

    private static Map<ResourceLocation, JsonElement> readAll(ResourceManager manager, String directory) {
        FileToIdConverter converter = FileToIdConverter.json(directory);
        Map<ResourceLocation, JsonElement> files = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> file : converter.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = converter.fileToId(file.getKey());
            try (Reader reader = file.getValue().openAsReader()) {
                files.put(id, JsonParser.parseReader(reader));
            } catch (Exception e) {
                ArcanaMod.log().error("Couldn't read {} file {} from pack {}", directory, id,
                        file.getValue().sourcePackId(), e);
            }
        }
        return files;
    }

    /** Links the files and makes them the server's research data. Runs on the main thread. */
    @Override
    protected void apply(Files files, ResourceManager manager, ProfilerFiller profiler) {
        ResearchData data = ResearchData.build(files.knowledge(), files.tabs(), files.entries());
        ResearchData.setServer(data);
        ArcanaMod.log().info("Loaded research: {} knowledge, {} tabs, {} entries", data.knowledge().size(),
                data.tabs().size(), data.entries().size());
    }
}

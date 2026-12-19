package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.common.research.KnowledgeImpl.Unlinked;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.ResearchEntry;
import io.pengudev.arcana.research.arcanum.Tab;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * One complete, linked set of knowledge, tabs and research entries, as loaded from datapacks on the
 * server or received from the server on a client. Never changed: a reload replaces it.
 *
 * <p>
 * The server and the client each keep their own copy, so in single player the client's copy never
 * replaces the server's.
 *
 * @param knowledge    knowledge by id, ordered by id
 * @param tabs         tabs by id, ordered by {@link Tab#sort()} and then id
 * @param entries      entries by id, ordered by id
 * @param entriesByTab each tab's entries, ordered by id
 */
public record ResearchData(Map<ResourceLocation, Knowledge> knowledge, Map<ResourceLocation, Tab> tabs,
                           Map<ResourceLocation, ResearchEntry> entries,
                           Map<ResourceLocation, List<ResearchEntry>> entriesByTab) {

    public static final ResearchData EMPTY = new ResearchData(Map.of(), Map.of(), Map.of(), Map.of());

    private static volatile ResearchData server = EMPTY;
    private static volatile ResearchData client = EMPTY;

    /** Returns the server's copy. */
    public static ResearchData server() {
        return server;
    }

    /** Returns the client's copy. */
    public static ResearchData client() {
        return client;
    }

    /** Returns the copy for the side the current thread is on. */
    public static ResearchData current() {
        return EffectiveSide.get().isClient() ? client : server;
    }

    /** Returns the copy for the given side. */
    public static ResearchData forSide(boolean isClient) {
        return isClient ? client : server;
    }

    public static void setServer(ResearchData data) {
        server = data;
    }

    public static void setClient(ResearchData data) {
        client = data;
    }

    // -----------------------------------------------------------------
    // Building
    // -----------------------------------------------------------------

    /**
     * Reads and links a full set of files. A file that can't be read, or that refers to something
     * missing or invalid, or that is part of a prerequisite or parent loop, is logged and left out,
     * and so is everything that depends on it.
     *
     * @param knowledgeFiles knowledge file contents by id
     * @param tabFiles       tab file contents by id
     * @param entryFiles     entry file contents by id
     */
    public static ResearchData build(Map<ResourceLocation, JsonElement> knowledgeFiles,
                                     Map<ResourceLocation, JsonElement> tabFiles,
                                     Map<ResourceLocation, JsonElement> entryFiles) {
        Map<ResourceLocation, KnowledgeImpl.Unlinked> unlinkedKnowledge = read("knowledge", knowledgeFiles,
                KnowledgeImpl.Unlinked::read);
        Map<ResourceLocation, TabImpl.Unlinked> unlinkedTabs = read("research tab", tabFiles,
                TabImpl.Unlinked::read);
        Map<ResourceLocation, ResearchEntryImpl.Unlinked> unlinkedEntries = read("research entry", entryFiles,
                ResearchEntryImpl.Unlinked::read);

        Map<ResourceLocation, Knowledge> knowledge = link("knowledge", unlinkedKnowledge,
                KnowledgeImpl.Unlinked::prerequisites, Unlinked::link);

        List<Tab> tabList = new ArrayList<>();
        unlinkedTabs.forEach((id, file) -> {
            Knowledge unlock = null;
            if (file.unlockKnowledge() != null) {
                unlock = knowledge.get(file.unlockKnowledge());
                if (unlock == null) {
                    ArcanaMod.log().error("Skipping research tab {}: unknown or invalid unlock knowledge {}", id,
                            file.unlockKnowledge());
                    return;
                }
            }
            tabList.add(file.link(unlock));
        });
        tabList.sort(Comparator.comparingInt(Tab::sort).thenComparing(Tab::id));
        Map<ResourceLocation, Tab> tabs = new LinkedHashMap<>();
        tabList.forEach(tab -> tabs.put(tab.id(), tab));

        Map<ResourceLocation, ResearchEntry> entries = link("research entry", unlinkedEntries,
                ResearchEntryImpl.Unlinked::parents,
                (file, parents) -> {
                    Tab tab = tabs.get(file.tab());
                    if (tab == null) {
                        throw new IllegalArgumentException("unknown or invalid tab " + file.tab());
                    }
                    Knowledge needed = null;
                    if (file.knowledge() != null) {
                        needed = knowledge.get(file.knowledge());
                        if (needed == null) {
                            throw new IllegalArgumentException("unknown or invalid knowledge " + file.knowledge());
                        }
                    }
                    return file.link(needed, tab, parents);
                });

        Map<ResourceLocation, List<ResearchEntry>> byTab = new LinkedHashMap<>();
        tabs.keySet().forEach(id -> byTab.put(id, new ArrayList<>()));
        entries.values().forEach(entry -> byTab.get(entry.arcanumTab().id()).add(entry));
        byTab.replaceAll((id, list) -> List.copyOf(list));

        return new ResearchData(Collections.unmodifiableMap(knowledge), Collections.unmodifiableMap(tabs),
                Collections.unmodifiableMap(entries), Collections.unmodifiableMap(byTab));
    }

    private static <T> Map<ResourceLocation, T> read(String kind, Map<ResourceLocation, JsonElement> files,
                                                     BiFunction<ResourceLocation, JsonObject, T> reader) {
        Map<ResourceLocation, T> read = new LinkedHashMap<>();
        files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(file -> {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(file.getValue(), kind);
                read.put(file.getKey(), reader.apply(file.getKey(), json));
            } catch (RuntimeException e) {
                ArcanaMod.log().error("Skipping {} {}: {}", kind, file.getKey(), e.getMessage());
            }
        });
        return read;
    }

    /**
     * Links files that refer to others of the same kind, such as knowledge and its prerequisites,
     * each after the ones it refers to.
     *
     * @param dependencies the ids a file refers to
     * @param build        makes the linked object from a file and the linked objects it refers to, in
     *                     the order {@code dependencies} gave; throws {@link IllegalArgumentException}
     *                     with a reason if it can't
     * @return the linked objects, in the order of {@code files}
     */
    private static <F, T> Map<ResourceLocation, T> link(String kind, Map<ResourceLocation, F> files,
                                                        Function<F, List<ResourceLocation>> dependencies,
                                                        BiFunction<F, List<T>, T> build) {
        Linker<F, T> linker = new Linker<>(kind, files, dependencies, build);
        Map<ResourceLocation, T> linked = new LinkedHashMap<>();
        for (ResourceLocation id : files.keySet()) {
            T value = linker.resolve(id);
            if (value != null) {
                linked.put(id, value);
            }
        }
        return linked;
    }

    private static final class Linker<F, T> {

        private final String kind;
        private final Map<ResourceLocation, F> files;
        private final Function<F, List<ResourceLocation>> dependencies;
        private final BiFunction<F, List<T>, T> build;
        /** Finished ids; a null value means the file was invalid. */
        private final Map<ResourceLocation, T> done = new HashMap<>();
        private final Map<ResourceLocation, Boolean> inProgress = new HashMap<>();

        Linker(String kind, Map<ResourceLocation, F> files, Function<F, List<ResourceLocation>> dependencies,
               BiFunction<F, List<T>, T> build) {
            this.kind = kind;
            this.files = files;
            this.dependencies = dependencies;
            this.build = build;
        }

        @Nullable
        T resolve(ResourceLocation id) {
            if (done.containsKey(id)) {
                return done.get(id);
            }
            if (inProgress.containsKey(id)) {
                ArcanaMod.log().error("Skipping {} {}: it is part of a loop", kind, id);
                return null;
            }
            inProgress.put(id, true);
            T result = null;
            try {
                F file = files.get(id);
                List<T> resolved = new ArrayList<>();
                for (ResourceLocation dependency : dependencies.apply(file)) {
                    if (!files.containsKey(dependency)) {
                        throw new IllegalArgumentException("refers to unknown or invalid " + kind + " " + dependency);
                    }
                    T value = resolve(dependency);
                    if (value == null) {
                        throw new IllegalArgumentException("refers to invalid " + kind + " " + dependency);
                    }
                    resolved.add(value);
                }
                result = build.apply(file, resolved);
            } catch (IllegalArgumentException e) {
                ArcanaMod.log().error("Skipping {} {}: {}", kind, id, e.getMessage());
            } finally {
                inProgress.remove(id);
                done.put(id, result);
            }
            return result;
        }
    }
}

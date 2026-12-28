package io.pengudev.arcana.datagen.research;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.research.KnowledgeImpl;
import io.pengudev.arcana.common.research.KnowledgeUnlocks;
import io.pengudev.arcana.common.research.ResearchDataLoader;
import io.pengudev.arcana.common.research.ResearchEntryImpl;
import io.pengudev.arcana.common.research.ResearchJson;
import io.pengudev.arcana.common.research.TabImpl;
import io.pengudev.arcana.common.research.page.EntityPage;
import io.pengudev.arcana.common.research.page.ImagePage;
import io.pengudev.arcana.common.research.page.MultiblockPage;
import io.pengudev.arcana.common.research.page.RecipePage;
import io.pengudev.arcana.common.research.page.SummaryPage;
import io.pengudev.arcana.common.research.page.TextPage;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeTrigger;
import io.pengudev.arcana.research.KnowledgeUnlock;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.EntryPage;
import io.pengudev.arcana.wand.DeviceEffect;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Generates the knowledge, research tab and research entry datapack files read by
 * {@link ResearchDataLoader}. Subclasses add them in {@link #addResearch()}. Each builder's
 * {@code build()} returns the new file's id, to pass to the builders that refer to it:
 *
 * <pre>{@code
 * ResourceLocation theory = knowledge("aspect_theory").aspects(aspect(ORDER, 2)).build();
 * ResourceLocation basics = tab("basics").name("arcana.arcanum.tab.basics").icon(Items.BOOK)
 *         .background(Constants.resource("textures/research/basics_bg.png")).build();
 * entry("aspect_theory", basics).knowledge(theory).at(0, 0).icon(Items.AMETHYST_SHARD)
 *         .name(Component.literal("Aspect Theory")).description(Component.literal("..."))
 *         .page(textPage("Aspect Theory", "...")).build();
 * }</pre>
 *
 * To refer to another mod's files, pass its id as a {@link ResourceLocation}.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public abstract class ResearchProvider implements DataProvider {

    private final PackOutput.PathProvider knowledgePaths;
    private final PackOutput.PathProvider tabPaths;
    private final PackOutput.PathProvider entryPaths;
    private final String modId;
    private final Map<ResourceLocation, JsonObject> knowledge = new LinkedHashMap<>();
    private final Map<ResourceLocation, JsonObject> tabs = new LinkedHashMap<>();
    private final Map<ResourceLocation, JsonObject> entries = new LinkedHashMap<>();

    /**
     * @param modId the namespace to write files under, {@code data/<modId>/arcana/...}
     */
    protected ResearchProvider(PackOutput output, String modId) {
        this.knowledgePaths = output.createPathProvider(PackOutput.Target.DATA_PACK,
                ResearchDataLoader.KNOWLEDGE_DIRECTORY);
        this.tabPaths = output.createPathProvider(PackOutput.Target.DATA_PACK, ResearchDataLoader.TAB_DIRECTORY);
        this.entryPaths = output.createPathProvider(PackOutput.Target.DATA_PACK,
                ResearchDataLoader.ENTRY_DIRECTORY);
        this.modId = modId;
    }

    /** Adds the files to generate, using {@link #knowledge}, {@link #tab} and {@link #entry}. */
    protected abstract void addResearch();

    /** Starts a knowledge file, {@code <modId>:<path>}. */
    protected KnowledgeBuilder knowledge(String path) {
        return new KnowledgeBuilder(ResourceLocation.fromNamespaceAndPath(modId, path));
    }

    /** Starts a knowledge file from a {@link ResourceLocation} */
    protected KnowledgeBuilder knowledge(ResourceLocation rl) {
        return new KnowledgeBuilder(rl);
    }

    /** Starts a research tab file, {@code <modId>:<path>}. */
    protected TabBuilder tab(String path) {
        return new TabBuilder(ResourceLocation.fromNamespaceAndPath(modId, path));
    }

    /** Starts a research entry file, {@code <modId>:<path>}, in a tab. */
    protected EntryBuilder entry(String path, ResourceLocation tab) {
        return new EntryBuilder(ResourceLocation.fromNamespaceAndPath(modId, path), tab);
    }

    /** Shorthand for a new {@link AspectStack}: knowledge costs are whole research points. */
    protected static AspectStack aspect(Aspect aspect, int amount) {
        return new AspectStack(aspect, amount);
    }

    /** A text page with a title. */
    protected static TextPage textPage(String title, String text) {
        return textPage("", title, text);
    }

    /** A text page with a title and an anchor other pages can link to. */
    protected static TextPage textPage(String anchor, String title, String text) {
        return new TextPage(anchor, new ArcanumText(title), false, true, new ArcanumText(text));
    }

    /** A bulleted summary page with a title. */
    protected static SummaryPage summaryPage(String title, String... points) {
        return new SummaryPage("", new ArcanumText(title), Arrays.stream(points).map(ArcanumText::new).toList());
    }

    /** A page showing a recipe, with text under it. */
    protected static RecipePage recipePage(ResourceLocation recipe, @Nullable String text) {
        return new RecipePage("", null, recipe.toString(), text == null ? null : new ArcanumText(text));
    }

    /** A page showing a region of a 256 by 256 texture, with a title and text under it. */
    protected static ImagePage imagePage(String title, ResourceLocation texture, int u, int v, int width, int height,
                                         @Nullable String text) {
        return new ImagePage("", new ArcanumText(title), texture, u, v, width, height, 256, 256, 1,
                text == null ? null : new ArcanumText(text));
    }

    /** A page showing an entity, named after it, turning, with text under it. */
    protected static EntityPage entityPage(EntityType<?> entity, @Nullable String text) {
        return new EntityPage("", null, BuiltInRegistries.ENTITY_TYPE.getKey(entity), "", 1, EntityPage.DEFAULT_HEIGHT,
                true, text == null ? null : new ArcanumText(text));
    }

    /** A page showing how to assemble a multiblock, named after what it makes, with text under it. */
    protected static MultiblockPage multiblockPage(Multiblock multiblock, @Nullable String text) {
        return new MultiblockPage("", null, multiblock.id(), text == null ? null : new ArcanumText(text));
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        knowledge.clear();
        tabs.clear();
        entries.clear();
        addResearch();
        List<CompletableFuture<?>> writes = new ArrayList<>();
        save(cache, writes, knowledgePaths, knowledge);
        save(cache, writes, tabPaths, tabs);
        save(cache, writes, entryPaths, entries);
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private static void save(CachedOutput cache, List<CompletableFuture<?>> writes, PackOutput.PathProvider paths,
                             Map<ResourceLocation, JsonObject> files) {
        files.forEach((id, json) -> writes.add(DataProvider.saveStable(cache, json, paths.json(id))));
    }

    @Override
    public String getName() {
        return "Research: " + modId;
    }

    /** Checks a file reads back, then adds it. */
    private ResourceLocation add(Map<ResourceLocation, JsonObject> files, String kind, ResourceLocation id,
                                 JsonObject json, BiFunction<ResourceLocation, JsonObject, ?> reader) {
        try {
            reader.apply(id, json);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Invalid %s %s: %s".formatted(kind, id, e.getMessage()), e);
        }
        if (files.putIfAbsent(id, json) != null) {
            throw new IllegalStateException("Duplicate %s %s".formatted(kind, id));
        }
        return id;
    }

    /** A knowledge file. See {@link KnowledgeImpl} for the format. */
    public final class KnowledgeBuilder {

        private final ResourceLocation id;
        private final List<ResourceLocation> prerequisites = new ArrayList<>();
        private AspectList aspects = AspectList.EMPTY;
        private int complexity = 1;
        private Knowledge.UnlockMethod unlockMethod = Knowledge.UnlockMethod.RESEARCH;
        private boolean milestone;
        private @Nullable KnowledgeTrigger trigger;
        private final Map<CorruptionType, Integer> corruption = new EnumMap<>(CorruptionType.class);
        private final List<KnowledgeUnlock> unlocks = new ArrayList<>();

        private KnowledgeBuilder(ResourceLocation id) {
            this.id = id;
        }

        /** Adds knowledge that must be unlocked first. */
        public KnowledgeBuilder prerequisites(ResourceLocation... knowledge) {
            prerequisites.addAll(Arrays.asList(knowledge));
            return this;
        }

        /** Sets the research points it costs to unlock. */
        public KnowledgeBuilder aspects(AspectStack... aspects) {
            this.aspects = AspectList.of(aspects);
            return this;
        }

        /** Sets how hard it is to research. Defaults to 1. */
        public KnowledgeBuilder complexity(int complexity) {
            this.complexity = complexity;
            return this;
        }

        /** Sets how it is unlocked. Defaults to {@link Knowledge.UnlockMethod#RESEARCH}. */
        public KnowledgeBuilder unlock(Knowledge.UnlockMethod method) {
            this.unlockMethod = method;
            return this;
        }

        /** Marks it as a milestone. */
        public KnowledgeBuilder milestone() {
            this.milestone = true;
            return this;
        }

        /** Sets what the player has to do in the world before they can unlock it. */
        public KnowledgeBuilder trigger(KnowledgeTrigger trigger) {
            this.trigger = trigger;
            return this;
        }

        /** Makes it forbidden: unlocking it gives this much of a kind of corruption. */
        public KnowledgeBuilder corruption(CorruptionType type, int amount) {
            corruption.put(type, amount);
            return this;
        }

        /** Adds something it unlocks for the players who have it. */
        public KnowledgeBuilder unlocks(ResourceLocation type, ResourceLocation id) {
            unlocks.add(new KnowledgeUnlock(type, id));
            return this;
        }

        /** Adds device effects a player gets on every casting device once they have unlocked it. */
        public KnowledgeBuilder deviceEffects(DeviceEffect... effects) {
            for (DeviceEffect effect : effects) {
                unlocks(KnowledgeUnlock.DEVICE_EFFECT, effect.id());
            }
            return this;
        }

        /** Adds the file and returns its id. */
        public ResourceLocation build() {
            JsonObject json = new JsonObject();
            if (!prerequisites.isEmpty()) {
                json.add("prerequisites", ResearchJson.writeIds(prerequisites));
            }
            if (!aspects.isEmpty()) {
                json.add("aspects", ResearchJson.encode(AspectList.CODEC, aspects));
            }
            json.addProperty("complexity", complexity);
            json.addProperty("unlock", unlockMethod.serializedName());
            if (milestone) {
                json.addProperty("milestone", true);
            }
            if (trigger != null) {
                json.add("trigger", trigger.serialize());
            }
            if (!corruption.isEmpty()) {
                JsonObject kinds = new JsonObject();
                corruption.forEach((type, amount) -> kinds.addProperty(type.serializedName(), amount));
                json.add("corruption", kinds);
            }
            if (!unlocks.isEmpty()) {
                json.add("unlocks", KnowledgeUnlocks.write(unlocks));
            }
            return add(knowledge, "knowledge", id, json, KnowledgeImpl.Unlinked::read);
        }
    }

    /** A research tab file. See {@link TabImpl} for the format. */
    public final class TabBuilder {

        private final ResourceLocation id;
        private @Nullable String name;
        private @Nullable ItemStack icon;
        private int sort;
        private @Nullable ResourceLocation background;
        private @Nullable ResourceLocation unlockKnowledge;

        private TabBuilder(ResourceLocation id) {
            this.id = id;
        }

        /** Sets the translation key of the tab's name. Required. */
        public TabBuilder name(String translationKey) {
            this.name = translationKey;
            return this;
        }

        /** Sets the icon. Required. */
        public TabBuilder icon(ItemLike item) {
            return icon(new ItemStack(item));
        }

        /** Sets the icon. Required. */
        public TabBuilder icon(ItemStack stack) {
            this.icon = stack.copy();
            return this;
        }

        /** Sets where the tab goes among the others, lowest first. Defaults to 0. */
        public TabBuilder sort(int sort) {
            this.sort = sort;
            return this;
        }

        /**
         * Sets the background texture. Defaults to {@link io.pengudev.arcana.research.arcanum.Tab#DEFAULT_BACKGROUND}.
         */
        public TabBuilder background(ResourceLocation texture) {
            this.background = texture;
            return this;
        }

        /** Sets knowledge the tab needs to be unlocked. Without it the tab is always unlocked. */
        public TabBuilder unlockKnowledge(ResourceLocation knowledge) {
            this.unlockKnowledge = knowledge;
            return this;
        }

        /** Adds the file and returns its id. */
        public ResourceLocation build() {
            JsonObject json = new JsonObject();
            if (name != null) {
                json.addProperty("name", name);
            }
            if (icon != null) {
                json.add("icon", ResearchJson.writeIcon(icon));
            }
            json.addProperty("sort", sort);
            if (background != null) {
                json.addProperty("background", background.toString());
            }
            if (unlockKnowledge != null) {
                json.addProperty("unlock_knowledge", unlockKnowledge.toString());
            }
            return add(tabs, "tab", id, json, TabImpl.Unlinked::read);
        }
    }

    /** A research entry file. See {@link ResearchEntryImpl} for the format. */
    public final class EntryBuilder {

        private final ResourceLocation id;
        private final ResourceLocation tab;
        private @Nullable ResourceLocation knowledge;
        private final List<ResourceLocation> parents = new ArrayList<>();
        private int x;
        private int y;
        private @Nullable ItemStack icon;
        private @Nullable Component name;
        private @Nullable Component description;
        private boolean hidden;
        private boolean showWhenAnyParentUnlocked;
        private boolean secret;
        private final List<EntryPage> pages = new ArrayList<>();

        private EntryBuilder(ResourceLocation id, ResourceLocation tab) {
            this.id = id;
            this.tab = tab;
        }

        /** Sets the knowledge the entry needs. Without it the entry is always unlocked. */
        public EntryBuilder knowledge(ResourceLocation knowledge) {
            this.knowledge = knowledge;
            return this;
        }

        /** Adds entries this one hangs off in the tab. */
        public EntryBuilder parents(ResourceLocation... entries) {
            parents.addAll(Arrays.asList(entries));
            return this;
        }

        /** Sets the entry's position in the tab. */
        public EntryBuilder at(int x, int y) {
            this.x = x;
            this.y = y;
            return this;
        }

        /** Sets the icon. Required. */
        public EntryBuilder icon(ItemLike item) {
            return icon(new ItemStack(item));
        }

        /** Sets the icon. Required. */
        public EntryBuilder icon(ItemStack stack) {
            this.icon = stack.copy();
            return this;
        }

        /** Sets the name. Required. */
        public EntryBuilder name(Component name) {
            this.name = name;
            return this;
        }

        /** Sets the description. Required. */
        public EntryBuilder description(Component description) {
            this.description = description;
            return this;
        }

        /** Hides the entry until it is available. */
        public EntryBuilder hidden() {
            this.hidden = true;
            return this;
        }

        /** Makes the entry available once any parent is unlocked, instead of all of them. */
        public EntryBuilder showWhenAnyParentUnlocked() {
            this.showWhenAnyParentUnlocked = true;
            return this;
        }

        /** Hides the entry until it is unlocked. */
        public EntryBuilder secret() {
            this.secret = true;
            return this;
        }

        /** Adds pages, in order. */
        public EntryBuilder page(EntryPage... pages) {
            this.pages.addAll(Arrays.asList(pages));
            return this;
        }

        /** Adds the file and returns its id. */
        public ResourceLocation build() {
            JsonObject json = new JsonObject();
            json.addProperty("tab", tab.toString());
            if (knowledge != null) {
                json.addProperty("knowledge", knowledge.toString());
            }
            if (!parents.isEmpty()) {
                json.add("parents", ResearchJson.writeIds(parents));
            }
            json.addProperty("x", x);
            json.addProperty("y", y);
            if (icon != null) {
                json.add("icon", ResearchJson.writeIcon(icon));
            }
            if (name != null) {
                json.add("name", ResearchJson.writeComponent(name));
            }
            if (description != null) {
                json.add("description", ResearchJson.writeComponent(description));
            }
            if (hidden) {
                json.addProperty("hidden", true);
            }
            if (showWhenAnyParentUnlocked) {
                json.addProperty("show_when_any_parent_unlocked", true);
            }
            if (secret) {
                json.addProperty("secret", true);
            }
            if (!pages.isEmpty()) {
                JsonArray pageArray = new JsonArray();
                pages.forEach(page -> pageArray.add(page.serialize()));
                json.add("pages", pageArray);
            }
            return add(entries, "research entry", id, json, ResearchEntryImpl.Unlinked::read);
        }
    }
}

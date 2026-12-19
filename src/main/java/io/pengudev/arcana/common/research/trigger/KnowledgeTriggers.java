package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.event.RegisterKnowledgeTriggerTypesEvent;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModLoader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Arcana's knowledge trigger types: {@code arcana:scan}, {@code arcana:advancement},
 * {@code arcana:craft}, and {@code arcana:all_of} and {@code arcana:any_of} to combine others. A type
 * whose player progress Arcana keeps registers its {@link TriggerProgress} here too. Also reads a
 * trigger of any registered type.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class KnowledgeTriggers {

    private static final Map<ResourceLocation, TriggerProgress<?>> PROGRESS = new LinkedHashMap<>();

    public static final KnowledgeTrigger.Reader SCAN = ArcanaRegistries.TRIGGER_TYPES.register(ScanTrigger.TYPE,
            ScanTrigger::read);
    public static final KnowledgeTrigger.Reader ADVANCEMENT = register(AdvancementTrigger::read,
            AdvancementProgress.INSTANCE);
    public static final KnowledgeTrigger.Reader CRAFT = register(CraftTrigger::read, CraftProgress.INSTANCE);
    public static final KnowledgeTrigger.Reader ALL_OF = ArcanaRegistries.TRIGGER_TYPES.register(AllOfTrigger.TYPE,
            AllOfTrigger::read);
    public static final KnowledgeTrigger.Reader ANY_OF = ArcanaRegistries.TRIGGER_TYPES.register(AnyOfTrigger.TYPE,
            AnyOfTrigger::read);

    public static void init() {}

    private static KnowledgeTrigger.Reader register(KnowledgeTrigger.Reader reader, TriggerProgress<?> progress) {
        PROGRESS.put(progress.type(), progress);
        return ArcanaRegistries.TRIGGER_TYPES.register(progress.type(), reader);
    }

    /** The progress of every trigger type that has any, in the order registered. */
    public static Collection<TriggerProgress<?>> progress() {
        return Collections.unmodifiableCollection(PROGRESS.values());
    }

    /** The progress of a trigger type, or null if it has none. */
    public static @Nullable TriggerProgress<?> progress(ResourceLocation type) {
        return PROGRESS.get(type);
    }

    /** The advancements named by the knowledge's {@link AdvancementTrigger}s, including inside other triggers. */
    public static Set<ResourceLocation> advancements(Collection<Knowledge> knowledge) {
        Set<ResourceLocation> advancements = new HashSet<>();
        for (Knowledge each : knowledge) {
            if (each.trigger() != null) {
                collectAdvancements(each.trigger(), advancements);
            }
        }
        return advancements;
    }

    private static void collectAdvancements(KnowledgeTrigger trigger, Set<ResourceLocation> into) {
        if (trigger instanceof AdvancementTrigger advancement) {
            into.add(advancement.advancement());
        } else if (trigger instanceof CompositeTrigger composite) {
            composite.triggers().forEach(each -> collectAdvancements(each, into));
        }
    }

    /**
     * Whether the trigger would be met if the player hadn't earned the advancement: whether it was met
     * just before they did.
     */
    public static boolean isMetWithout(KnowledgeTrigger trigger, Player player, ResourceLocation advancement) {
        if (trigger instanceof AdvancementTrigger named) {
            return !named.advancement().equals(advancement) && named.isMet(player);
        }
        if (trigger instanceof AllOfTrigger all) {
            return all.triggers().stream().allMatch(each -> isMetWithout(each, player, advancement));
        }
        if (trigger instanceof AnyOfTrigger any) {
            return any.triggers().stream().anyMatch(each -> isMetWithout(each, player, advancement));
        }
        return trigger.isMet(player);
    }

    /** Lets other mods register their trigger types. Called once, during common setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(
                new RegisterKnowledgeTriggerTypesEvent(ArcanaRegistries.TRIGGER_TYPES::register));
    }

    /** Reads a trigger, picking its reader by its {@code "type"}. */
    public static KnowledgeTrigger read(JsonObject json) {
        String typeName = GsonHelper.getAsString(json, "type");
        ResourceLocation type = ResourceLocation.tryParse(typeName);
        KnowledgeTrigger.Reader reader = type != null ? ArcanaRegistries.TRIGGER_TYPES.get(type) : null;
        if (reader == null) {
            throw new JsonParseException("Unknown trigger type '%s'".formatted(typeName));
        }
        return reader.read(type, json);
    }
}

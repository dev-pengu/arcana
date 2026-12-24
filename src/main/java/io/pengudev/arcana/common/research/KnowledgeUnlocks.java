package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.event.RegisterKnowledgeUnlockTypesEvent;
import io.pengudev.arcana.research.KnowledgeUnlock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.fml.ModLoader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class KnowledgeUnlocks {

    public static final KnowledgeUnlock.Type DEVICE_EFFECT = ArcanaRegistries.UNLOCK_TYPES.register(
            KnowledgeUnlock.DEVICE_EFFECT, id -> ArcanaWandParts.effect(id) != null);

    /** Whether every mod has registered its content, so unlocks can be checked as they load. */
    private static boolean checking;

    public static void init() {}

    /** Lets other mods register their unlock types. Called once, during common setup, after wand parts. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(
                new RegisterKnowledgeUnlockTypesEvent(ArcanaRegistries.UNLOCK_TYPES::register));
        checking = true;
    }

    /**
     * Reads {@code "unlocks": [{"type": "arcana:device_effect", "id": "arcana:double_draw"}]}. Unknown types and ids
     * are reported, not refused, so the knowledge still loads.
     */
    public static List<KnowledgeUnlock> read(ResourceLocation knowledge, JsonObject json) {
        List<KnowledgeUnlock> unlocks = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "unlocks", new JsonArray())) {
            JsonObject entry = GsonHelper.convertToJsonObject(element, "unlocks");
            KnowledgeUnlock unlock = new KnowledgeUnlock(id(entry, "type"), id(entry, "id"));
            if (checking) {
                check(knowledge, unlock);
            }
            unlocks.add(unlock);
        }
        return unlocks;
    }

    public static JsonArray write(List<KnowledgeUnlock> unlocks) {
        JsonArray array = new JsonArray();
        for (KnowledgeUnlock unlock : unlocks) {
            JsonObject entry = new JsonObject();
            entry.addProperty("type", unlock.type().toString());
            entry.addProperty("id", unlock.id().toString());
            array.add(entry);
        }
        return array;
    }

    private static void check(ResourceLocation knowledge, KnowledgeUnlock unlock) {
        KnowledgeUnlock.Type type = ArcanaRegistries.UNLOCK_TYPES.get(unlock.type());
        if (type == null) {
            ArcanaMod.log().warn("Knowledge {} has an unlock of unknown type {}", knowledge, unlock.type());
        } else if (!type.exists(unlock.id())) {
            ArcanaMod.log().warn("Knowledge {} unlocks unknown {} {}", knowledge, unlock.type(), unlock.id());
        }
    }

    private static ResourceLocation id(JsonObject entry, String key) {
        String value = GsonHelper.getAsString(entry, key);
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new JsonParseException("Invalid id '%s' in an unlock's '%s'".formatted(value, key));
        }
        return id;
    }
}

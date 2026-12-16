package io.pengudev.arcana.common.research;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Reading and writing helpers for the research datapack files. Readers throw
 * {@link JsonParseException} with a message saying what is wrong.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResearchJson {

    public static ResourceLocation id(JsonObject json, String key) {
        return parseId(GsonHelper.getAsString(json, key), key);
    }

    public static @Nullable ResourceLocation optionalId(JsonObject json, String key) {
        return json.has(key) ? id(json, key) : null;
    }

    public static List<ResourceLocation> ids(JsonObject json, String key) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, key, new JsonArray())) {
            ids.add(parseId(GsonHelper.convertToString(element, key), key));
        }
        return ids;
    }

    public static JsonArray writeIds(List<ResourceLocation> ids) {
        JsonArray array = new JsonArray();
        ids.forEach(id -> array.add(id.toString()));
        return array;
    }

    private static ResourceLocation parseId(String value, String key) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new JsonParseException("Invalid id '%s' in '%s'".formatted(value, key));
        }
        return id;
    }

    public static Component component(JsonObject json, String key) {
        if (!json.has(key)) {
            throw new JsonParseException("Missing '%s'".formatted(key));
        }
        Component component = Component.Serializer.fromJson(json.get(key));
        if (component == null) {
            throw new JsonParseException("Invalid text in '%s'".formatted(key));
        }
        return component;
    }

    public static JsonElement writeComponent(Component component) {
        return Component.Serializer.toJsonTree(component);
    }

    /** Reads an item, either as an item id or as a full stack: {@code {"id": ..., "Count": ..., "tag": ...}}. */
    public static ItemStack icon(JsonObject json, String key) {
        JsonElement element = json.get(key);
        if (element == null) {
            throw new JsonParseException("Missing '%s'".formatted(key));
        }
        if (element.isJsonPrimitive()) {
            ResourceLocation id = parseId(element.getAsString(), key);
            return new ItemStack(BuiltInRegistries.ITEM.getOptional(id)
                    .orElseThrow(() -> new JsonParseException("Unknown item '%s' in '%s'".formatted(id, key))));
        }
        return decode(ItemStack.CODEC, element, key);
    }

    /** Writes an item as its id if it is a single plain item, or as a full stack otherwise. */
    public static JsonElement writeIcon(ItemStack stack) {
        if (stack.getCount() == 1 && !stack.hasTag()) {
            return new JsonPrimitive(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        return encode(ItemStack.CODEC, stack);
    }

    public static <T> T decode(Codec<T> codec, JsonElement json, String key) {
        return codec.parse(JsonOps.INSTANCE, json).getOrThrow(false,
                error -> {
                    throw new JsonParseException("Invalid '%s': %s".formatted(key, error));
                });
    }

    public static <T> JsonElement encode(Codec<T> codec, T value) {
        return codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow(false, error -> {});
    }
}

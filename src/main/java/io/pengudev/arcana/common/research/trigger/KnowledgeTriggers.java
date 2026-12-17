package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.event.RegisterKnowledgeTriggerTypesEvent;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.fml.ModLoader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Arcana's knowledge trigger types, and reading a trigger of any registered type. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class KnowledgeTriggers {

    public static final KnowledgeTrigger.Reader SCAN = ArcanaRegistries.TRIGGER_TYPES.register(ScanTrigger.TYPE,
            ScanTrigger::read);

    public static void init() {}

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

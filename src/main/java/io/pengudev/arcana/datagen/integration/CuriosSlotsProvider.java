package io.pengudev.arcana.datagen.integration;

import io.pengudev.arcana.Constants;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Arcana's Curios slots: defines the monocle slot for the Research Monocle, and gives players it and the head slot
 * the Goggles of Revealing are worn in.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CuriosSlotsProvider implements DataProvider {

    /** Arcana's own slot for the Research Monocle. Items tagged {@code curios:monocle} go in it. */
    public static final String MONOCLE = "monocle";

    private final PackOutput output;

    public CuriosSlotsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path curios = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(Constants.MOD_ID).resolve("curios");

        JsonObject monocle = new JsonObject();
        monocle.addProperty("order", 41);
        monocle.addProperty("size", 1);
        monocle.addProperty("icon", Constants.MOD_ID + ":slot/monocle");
        JsonArray validators = new JsonArray();
        validators.add("curios:tag");
        monocle.add("validators", validators);

        JsonObject entities = new JsonObject();
        JsonArray types = new JsonArray();
        types.add("player");
        entities.add("entities", types);
        JsonArray slots = new JsonArray();
        slots.add("head");
        slots.add(MONOCLE);
        entities.add("slots", slots);

        return CompletableFuture.allOf(
                DataProvider.saveStable(cache, monocle, curios.resolve("slots/" + MONOCLE + ".json")),
                DataProvider.saveStable(cache, entities, curios.resolve("entities/arcana.json")));
    }

    @Override
    public String getName() {
        return "Arcana Curios slots";
    }
}

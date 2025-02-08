package io.pengudev.arcana.api.datagen.research.scan;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.pengudev.arcana.api.essence.EssenceList;
import io.pengudev.arcana.api.essence.EssenceStack;
import lombok.Getter;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

@Getter
public abstract class ScanResultModel {
    protected ResourceLocation id;
    protected ResourceLocation type;
    protected EssenceList scanResult;

    protected ScanResultModel(ResourceLocation id, ResourceLocation type, EssenceList scanResult) {
        this.type = type;
        this.id = Objects.requireNonNull(id);
        this.scanResult = scanResult;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", type.toString());
        JsonArray jsonArray = new JsonArray();
        for (var essence : scanResult) {
            jsonArray.add(EssenceStack.CODEC.encodeStart(JsonOps.INSTANCE, essence).get().orThrow());
        }
        json.add("scan_result", jsonArray);
        return json;
    }
}

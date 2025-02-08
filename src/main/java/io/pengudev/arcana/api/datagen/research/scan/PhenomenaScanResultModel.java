package io.pengudev.arcana.api.datagen.research.scan;

import com.google.gson.JsonObject;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.essence.EssenceList;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.resources.ResourceLocation;

@Getter
public class PhenomenaScanResultModel extends ScanResultModel {
    private final String phenomenaId;

    @Builder
    public PhenomenaScanResultModel(ResourceLocation id, String phenomenaId, EssenceList essenceList) {
        super(id, ArcanaConstants.Scan.PHENOMENA, essenceList);
        this.phenomenaId = phenomenaId;
    }

    @Override
    public JsonObject toJson() {
        var json = super.toJson();
        json.addProperty("phenomena_id", phenomenaId);
        return json;
    }
}

package io.pengudev.arcana.api.datagen.arcanum.condition;

import com.google.gson.JsonObject;
import com.klikli_dev.modonomicon.api.datagen.book.condition.BookConditionModel;
import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.api.ArcanaConstants;
import lombok.Builder;
import lombok.Getter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;


@Builder
public class ResearchCompleteConditionModel extends BookConditionModel {

    @Getter
    private final ResourceLocation researchId;

    protected ResearchCompleteConditionModel(ResourceLocation researchId, Component tooltip, String tooltipString) {
        super(ArcanaConstants.Condition.RESEARCH_COMPLETE, tooltip, tooltipString);
        this.researchId = researchId;
    }

    @Override
    public JsonObject toJson() {
        var json = super.toJson();
        json.addProperty("research_id", this.researchId.toString());
        return json;
    }
}

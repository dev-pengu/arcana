package io.pengudev.arcana.common.core.book.condition;

import com.google.gson.JsonObject;
import com.klikli_dev.modonomicon.book.conditions.BookCondition;
import com.klikli_dev.modonomicon.book.conditions.context.BookConditionContext;
import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.api.ArcanaConstants;
import io.pengudev.arcana.api.registry.ArcanaRegistries;
import io.pengudev.arcana.common.core.research.ResearchManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.UUID;

public class ResearchCompleteCondition extends BookCondition {
    protected ResourceLocation researchId;

    public ResearchCompleteCondition(Component tooltip, ResourceLocation researchId) {
        super(tooltip);
        this.researchId = researchId;
    }

    @Override
    public ResourceLocation getType() {
        return ArcanaConstants.Condition.RESEARCH_COMPLETE;
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer) {
        buffer.writeBoolean(this.tooltip != null);
        if (this.tooltip != null) {
            buffer.writeComponent(this.tooltip);
        }
        buffer.writeResourceLocation(this.researchId);
    }

    @Override
    public boolean test(BookConditionContext context, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            UUID playerUUID = serverPlayer.getUUID();
            return ResearchManager.instance().isResearchComplete(playerUUID, this.researchId);
        }
        return false;
    }

    @Override
    public List<Component> getTooltip(Player player, BookConditionContext context) {
        if (this.tooltip != null) {
            return List.of(this.tooltip);
        }

        var tooltip = Component.translatable("tooltip.condition.research", ArcanaRegistries.RESEARCH.get(this.researchId).getDisplayName());

        return List.of(tooltip);
    }

    public static ResearchCompleteCondition fromJson(JsonObject json) {
        var researchId = new ResourceLocation(GsonHelper.getAsString(json, "research_id"));

        Component tooltip = null;

        if (json.has("tooltip")) {
            tooltip = tooltipFromJson(json);
        }

        return new ResearchCompleteCondition(tooltip, researchId);
    }

    public static ResearchCompleteCondition fromNetwork(FriendlyByteBuf buf) {
        var tooltip = buf.readBoolean() ? buf.readComponent() : null;
        var researchId = buf.readResourceLocation();
        return new ResearchCompleteCondition(tooltip, researchId);
    }


}

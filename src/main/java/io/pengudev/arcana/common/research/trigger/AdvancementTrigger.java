package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.ClientAdvancementTitles;
import io.pengudev.arcana.client.research.ClientAdvancementTriggers;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.server.ServerLifecycleHooks;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

/**
 * Met once the player has earned an advancement:
 *
 * <pre>{@code
 * {"type": "arcana:advancement", "advancement": "minecraft:story/enter_the_nether"}
 * }</pre>
 *
 * Any advancement works, including datapack ones with no display, which makes this the way to gate
 * knowledge on anything vanilla advancements can detect: obtaining an item, entering a dimension,
 * killing a mob, and so on. An advancement that doesn't exist is never met.
 *
 * <p>
 * The server tells the client which of these advancements the player has earned (see
 * {@link ClientAdvancementTriggers}), since vanilla doesn't send the client every advancement.
 *
 * @param advancement the advancement's id
 */
public record AdvancementTrigger(ResourceLocation advancement) implements KnowledgeTrigger {

    public static final ResourceLocation TYPE = Constants.resource("advancement");

    public static AdvancementTrigger read(ResourceLocation type, JsonObject json) {
        String value = GsonHelper.getAsString(json, "advancement");
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new JsonParseException("Invalid 'advancement': " + value);
        }
        return new AdvancementTrigger(id);
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean isMet(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return isDone(serverPlayer, advancement);
        }
        return player.level().isClientSide && player.isLocalPlayer() && ClientAdvancementTriggers.isDone(advancement);
    }

    public static boolean isDone(ServerPlayer player, ResourceLocation id) {
        Advancement found = player.server.getAdvancements().getAdvancement(id);
        return found != null && player.getAdvancements().getOrStartProgress(found).isDone();
    }

    @Override
    public @Nullable Component description() {
        Advancement found = find();
        DisplayInfo display = found != null ? found.getDisplay() : null;
        if (display == null || (display.isHidden() && !ClientAdvancementTriggers.isDone(advancement))) {
            return null;
        }
        return TriggerText.ADVANCEMENT.get(display.getTitle());
    }

    private @Nullable Advancement find() {
        if (FMLEnvironment.dist.isClient()) {
            Advancement found = ClientAdvancementTitles.get(advancement);
            if (found != null) {
                return found;
            }
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.getAdvancements().getAdvancement(advancement) : null;
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE.toString());
        json.addProperty("advancement", advancement.toString());
        return json;
    }
}

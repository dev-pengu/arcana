package io.pengudev.arcana.client;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientAdvancementTitles {

    public static @Nullable Advancement get(ResourceLocation id) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null ? connection.getAdvancements().getAdvancements().get(id) : null;
    }
}

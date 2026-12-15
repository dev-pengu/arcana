package io.pengudev.arcana;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Constants {

    public static final String MOD_ID = "arcana";
    public static final String MOD_NAME = "Arcana";
    public static final boolean SEND_BUGS = true;
    public static final String BUG_REPORT_URL = "https://bug-report-relay.pengudev.workers.dev/v1/projects/arcana/reports";
    public static final String DISCORD_INVITE_URL = "https://discord.gg/bRBsXf74Rx";

    public static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static ResourceLocation resource(String modId, String path) {
        return ResourceLocation.fromNamespaceAndPath(modId, path);
    }

    public static ResourceLocation parseResource(String resourceLocation) {
        return ResourceLocation.parse(resourceLocation);
    }
}

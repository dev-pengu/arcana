package io.pengudev.arcana.api;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.resources.ResourceLocation;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ArcanaConstants {
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class Data {
        public static final String RESEARCH_DATA_PATH = ArcanaApi.ID + "/research";
        public static final String RESEARCH_TRIGGER_PATH = RESEARCH_DATA_PATH + "/trigger";
        public static final String SCAN_DATA_PATH = ArcanaApi.ID + "/scan";
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class Condition {
        public static final ResourceLocation RESEARCH_COMPLETE = new ResourceLocation(ArcanaApi.ID, "research_completed");
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class Trigger {
        public static final ResourceLocation ITEM = new ResourceLocation(ArcanaApi.ID, "item");
        public static final ResourceLocation ESSENCE = new ResourceLocation(ArcanaApi.ID, "essence");
        public static final ResourceLocation ENTITY = new ResourceLocation(ArcanaApi.ID, "entity");
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class Scan {
        public static final ResourceLocation ITEM = new ResourceLocation(ArcanaApi.ID, "item");
        public static final ResourceLocation PHENOMENA = new ResourceLocation(ArcanaApi.ID, "essence");
        public static final ResourceLocation ENTITY = new ResourceLocation(ArcanaApi.ID, "entity");
    }
}

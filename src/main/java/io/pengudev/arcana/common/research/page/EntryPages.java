package io.pengudev.arcana.common.research.page;

import io.pengudev.arcana.common.registry.ArcanaRegistries;
import io.pengudev.arcana.event.RegisterEntryPageTypesEvent;
import io.pengudev.arcana.research.arcanum.EntryPage;
import io.pengudev.arcana.research.arcanum.EntryPageType;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.fml.ModLoader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Arcana's page types, and reading a page of any registered type. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EntryPages {

    public static final EntryPageType TEXT = ArcanaRegistries.PAGE_TYPES.register(TextPage.TYPE, TextPage::read);
    public static final EntryPageType RECIPE = ArcanaRegistries.PAGE_TYPES.register(RecipePage.TYPE,
            RecipePage::read);
    public static final EntryPageType SUMMARY = ArcanaRegistries.PAGE_TYPES.register(SummaryPage.TYPE,
            SummaryPage::read);
    public static final EntryPageType IMAGE = ArcanaRegistries.PAGE_TYPES.register(ImagePage.TYPE, ImagePage::read);
    public static final EntryPageType ENTITY = ArcanaRegistries.PAGE_TYPES.register(EntityPage.TYPE,
            EntityPage::read);
    public static final EntryPageType MULTIBLOCK = ArcanaRegistries.PAGE_TYPES.register(MultiblockPage.TYPE,
            MultiblockPage::read);

    public static void init() {}

    /** Lets other mods register their page types. Called once, during common setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(
                new RegisterEntryPageTypesEvent(ArcanaRegistries.PAGE_TYPES::register));
    }

    /** Reads a page, picking its reader by its {@code "type"}. */
    public static EntryPage read(JsonObject json) {
        String typeName = GsonHelper.getAsString(json, "type");
        ResourceLocation type = ResourceLocation.tryParse(typeName);
        EntryPageType reader = type != null ? ArcanaRegistries.PAGE_TYPES.get(type) : null;
        if (reader == null) {
            throw new JsonParseException("Unknown page type '%s'".formatted(typeName));
        }
        return reader.read(type, GsonHelper.getAsString(json, "anchor", ""), json);
    }
}

package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.client.arcanum.PageElement;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.client.event.RegisterPageLayoutsEvent;
import io.pengudev.arcana.client.gui.arcanum.ArcanumGuiText;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.research.page.EntityPage;
import io.pengudev.arcana.common.research.page.ImagePage;
import io.pengudev.arcana.common.research.page.MultiblockPage;
import io.pengudev.arcana.common.research.page.RecipePage;
import io.pengudev.arcana.common.research.page.SummaryPage;
import io.pengudev.arcana.common.research.page.TextPage;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.EntityEntryPage;
import io.pengudev.arcana.research.arcanum.EntryPage;
import io.pengudev.arcana.research.arcanum.ImageEntryPage;
import io.pengudev.arcana.research.arcanum.MultiblockEntryPage;
import io.pengudev.arcana.research.arcanum.RecipeEntryPage;
import io.pengudev.arcana.research.arcanum.SummaryEntryPage;
import io.pengudev.arcana.research.arcanum.TextEntryPage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fml.ModLoader;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns entry pages into book pages: each page type's {@link PageLayout} describes a page as
 * elements, and {@link PageComposer} lays them out over as many book pages as they need. Other mods
 * register layouts for their own page types with {@link RegisterPageLayoutsEvent}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PageLayouts {

    /** A layout with the class of the pages it takes, so pages can be checked before it gets them. */
    private record Registered<T extends EntryPage>(Class<T> pageClass, PageLayout<? super T> layout) {

        List<PageElement> layout(EntryPage page) {
            return layout.layout(pageClass.cast(page));
        }
    }

    private static final Map<ResourceLocation, Registered<?>> LAYOUTS = new HashMap<>();

    static {
        register(TextPage.TYPE, TextEntryPage.class, PageLayouts::text);
        register(SummaryPage.TYPE, SummaryEntryPage.class, PageLayouts::summary);
        register(RecipePage.TYPE, RecipeEntryPage.class, PageLayouts::recipe);
        register(ImagePage.TYPE, ImageEntryPage.class, PageLayouts::image);
        register(EntityPage.TYPE, EntityEntryPage.class, PageLayouts::entity);
        register(MultiblockPage.TYPE, MultiblockEntryPage.class, PageLayouts::multiblock);
    }

    private static <T extends EntryPage> void register(ResourceLocation type, Class<T> pageClass,
                                                       PageLayout<? super T> layout) {
        LAYOUTS.put(type, new Registered<>(pageClass, layout));
    }

    /** Lets other mods register their layouts. Called once, during client setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(new RegisterPageLayoutsEvent(PageLayouts::register));
    }

    /** Lays out an entry page over as many book pages as it needs: at least one. */
    public static List<BookPage> layout(EntryPage page, Font font) {
        Registered<?> registered = LAYOUTS.get(page.type());
        if (registered == null) {
            return error(font, ArcanumGuiText.UNKNOWN_PAGE.text(page.type().toString()));
        }
        if (!registered.pageClass().isInstance(page)) {
            ArcanaMod.log().warn("Page of type {} is a {}, but its layout takes a {}", page.type(),
                    page.getClass().getName(), registered.pageClass().getName());
            return error(font, ArcanumGuiText.PAGE_LAYOUT_FAILED.text(page.type().toString()));
        }
        try {
            return PageComposer.compose(registered.layout(page), font);
        } catch (RuntimeException e) {
            ArcanaMod.log().error("Couldn't lay out a page of type {}", page.type(), e);
            return error(font, ArcanumGuiText.PAGE_LAYOUT_FAILED.text(page.type().toString()));
        }
    }

    private static List<BookPage> error(Font font, Component message) {
        return PageComposer.compose(List.of(PageElement.Text.of(
                message.copy().withStyle(style -> style.withColor(PageComposer.ERROR_COLOR)))), font);
    }

    private static List<PageElement> text(TextEntryPage page) {
        List<PageElement> elements = new ArrayList<>();
        if (page.title() != null) {
            elements.add(new PageElement.Title(page.title(), page.showTitleSeparator()));
        }
        elements.add(new PageElement.Text(page.text()));
        return elements;
    }

    private static List<PageElement> summary(SummaryEntryPage page) {
        List<PageElement> elements = new ArrayList<>();
        if (page.title() != null) {
            elements.add(new PageElement.Title(page.title()));
        }
        elements.add(new PageElement.Bullets(page.points()));
        return elements;
    }

    /**
     * A recipe page: the title, which defaults to the result's name, the recipe, then the text.
     */
    private static List<PageElement> recipe(RecipeEntryPage page) {
        List<PageElement> elements = new ArrayList<>();
        ResourceLocation id = ResourceLocation.tryParse(page.recipeId());
        ArcanumText title = page.title();
        if (title == null) {
            Recipe<?> recipe = PageComposer.findRecipe(id);
            Minecraft minecraft = Minecraft.getInstance();
            if (recipe != null && minecraft.level != null) {
                title = new ArcanumText(recipe.getResultItem(minecraft.level.registryAccess()).getHoverName());
            }
        }
        if (title != null) {
            elements.add(new PageElement.Title(title));
        }
        if (id != null) {
            elements.add(new PageElement.Recipe(id));
        } else {
            elements.add(PageElement.Text.of(ArcanumGuiText.RECIPE_NOT_FOUND.text(page.recipeId())
                    .withStyle(style -> style.withColor(PageComposer.ERROR_COLOR))));
        }
        if (page.text() != null) {
            elements.add(new PageElement.Text(page.text()));
        }
        return elements;
    }

    /** An image page: the title, the picture, then the text. */
    private static List<PageElement> image(ImageEntryPage page) {
        List<PageElement> elements = new ArrayList<>();
        if (page.title() != null) {
            elements.add(new PageElement.Title(page.title()));
        }
        elements.add(new PageElement.Image(page.image(), page.u(), page.v(), page.width(), page.height(),
                page.textureWidth(), page.textureHeight(), page.scale()));
        if (page.text() != null) {
            elements.add(new PageElement.Text(page.text()));
        }
        return elements;
    }

    /**
     * An entity page: the title, which defaults to the entity's name, the entity, then the text. An
     * entity that isn't installed is shown as a line of red text instead.
     */
    private static List<PageElement> entity(EntityEntryPage page) {
        List<PageElement> elements = new ArrayList<>();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(page.entity()).orElse(null);
        ArcanumText title = page.title();
        if (title == null && type != null) {
            title = new ArcanumText(type.getDescription());
        }
        if (title != null) {
            elements.add(new PageElement.Title(title));
        }
        if (type != null) {
            elements.add(new PageElement.Custom(page.height(), new EntityRenderer(page)));
        } else {
            elements.add(PageElement.Text.of(ArcanumGuiText.UNKNOWN_ENTITY.text(page.entity().toString())
                    .withStyle(style -> style.withColor(PageComposer.ERROR_COLOR))));
        }
        if (page.text() != null) {
            elements.add(new PageElement.Text(page.text()));
        }
        return elements;
    }

    /**
     * A multiblock page: the title, which defaults to what the multiblock makes, the item to click it
     * with above the structure, then the text. A multiblock that doesn't exist is shown as a line of
     * red text instead.
     */
    private static List<PageElement> multiblock(MultiblockEntryPage page) {
        List<PageElement> elements = new ArrayList<>();
        Multiblock multiblock = ArcanaMultiblocks.get(page.multiblock());
        ArcanumText title = page.title();
        if (title == null && multiblock != null) {
            title = new ArcanumText(multiblock.name());
        }
        if (title != null) {
            elements.add(new PageElement.Title(title));
        }
        if (multiblock != null) {
            MultiblockRenderer renderer = new MultiblockRenderer(multiblock);
            elements.add(new PageElement.Custom(renderer.height(), renderer));
        } else {
            elements.add(PageElement.Text.of(ArcanumGuiText.UNKNOWN_MULTIBLOCK.text(page.multiblock().toString())
                    .withStyle(style -> style.withColor(PageComposer.ERROR_COLOR))));
        }
        if (page.text() != null) {
            elements.add(new PageElement.Text(page.text()));
        }
        return elements;
    }
}

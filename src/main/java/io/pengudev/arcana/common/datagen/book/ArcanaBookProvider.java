package io.pengudev.arcana.common.datagen.book;

import com.klikli_dev.modonomicon.api.datagen.BookProvider;
import com.klikli_dev.modonomicon.api.datagen.ModonomiconLanguageProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookModel;
import com.klikli_dev.modonomicon.datagen.book.FeaturesCategoryProvider;
import com.klikli_dev.modonomicon.datagen.book.FormattingCategoryProvider;
import io.pengudev.arcana.ArcanaMod;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

public class ArcanaBookProvider extends BookProvider {

    public ArcanaBookProvider(PackOutput packOutput, ModonomiconLanguageProvider lang, ModonomiconLanguageProvider... translations) {
        super("arcanum", packOutput, ArcanaMod.MODID, lang, translations);
    }

    @Override
    protected void registerDefaultMacros() {

    }

    @Override
    protected BookModel generateBook() {
        this.lang().add(this.context().bookName(), "Arcanum");

        // call CategoryProviders to setup categories

        // setup commands

        var demoBook = BookModel.create(this.modLoc("arcanum"), this.context().bookName())
                .withTooltip(this.context().bookTooltip())
                .withModel(new ResourceLocation("modonomicon:modonomicon_red"))
                .withBookTextOffsetX(5)
                .withBookTextOffsetY(5)
                .withBookTextOffsetWidth(-5)
                // chain categories and commands here
                .withAllowOpenBooksWithInvalidLinks(true);
        return demoBook;
    }
}

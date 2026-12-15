package io.pengudev.arcana.datagen;

import io.pengudev.arcana.common.registry.ArcanaRegistration;
import io.pengudev.arcana.datagen.handlers.LangHandler;
import io.pengudev.arcana.datagen.handlers.TagsHandler;

import net.minecraftforge.eventbus.api.IEventBus;

import com.tterrag.registrate.providers.ProviderType;

public final class ArcanaDatagen {

    public static void init(IEventBus bus) {
        ArcanaRegistration.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, TagsHandler::initItem);
        ArcanaRegistration.REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, TagsHandler::initBlock);
        ArcanaRegistration.REGISTRATE.addDataGenerator(ProviderType.LANG, LangHandler::init);
        bus.addListener(DatapackData::gatherData);
    }
}

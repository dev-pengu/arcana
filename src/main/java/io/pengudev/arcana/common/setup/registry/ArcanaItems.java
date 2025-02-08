package io.pengudev.arcana.common.setup.registry;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.common.items.ResearchNoteItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

public class ArcanaItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ArcanaMod.MODID);


    public static final RegistryWrapper<ResearchNoteItem> RESEARCH_NOTE = register("research_note", ResearchNoteItem::new);


    public static <T extends Item> RegistryWrapper<T> register(String name, Supplier<T> item) {
        return new RegistryWrapper<>(ITEMS.register(name, item));
    }

}

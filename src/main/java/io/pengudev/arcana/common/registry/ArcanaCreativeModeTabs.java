package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.CreativeTabVariants;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tterrag.registrate.util.entry.RegistryEntry;

public class ArcanaCreativeModeTabs {

    // TODO update icon
    public static RegistryEntry<CreativeModeTab> DEFAULT = ArcanaRegistration.REGISTRATE
            .defaultCreativeTab("arcana",
                    builder -> builder
                            .displayItems(
                                    new RegistrateDisplayItemsGenerator("arcana", ArcanaRegistration.REGISTRATE))
                            .icon(() -> new ItemStack(Items.DIRT))
                            .title(ArcanaRegistration.REGISTRATE.addLang("arcanaGroup", Constants.resource("arcana"),
                                    Constants.MOD_NAME))
                            .build())
            .register();

    public static void init() {}

    public static class RegistrateDisplayItemsGenerator implements CreativeModeTab.DisplayItemsGenerator {

        public final String name;
        public final ArcanaRegistrate registrate;

        public RegistrateDisplayItemsGenerator(String name, ArcanaRegistrate registrate) {
            this.name = name;
            this.registrate = registrate;
        }

        @Override
        public void accept(CreativeModeTab.ItemDisplayParameters itemDisplayParameters, CreativeModeTab.Output output) {
            var tab = registrate.get(name, Registries.CREATIVE_MODE_TAB);
            for (var entry : registrate.getAll(Registries.BLOCK)) {
                Item item = entry.get().asItem();
                if (item == Items.AIR)
                    continue;
                if (entry.get() instanceof CreativeTabVariants variants) {
                    variants.creativeTabStacks(itemDisplayParameters.holders()).forEach(output::accept);
                    continue;
                }
                output.accept(item);
            }
            for (var entry : registrate.getAll(Registries.ITEM)) {
                Item item = entry.get();
                if (item instanceof CreativeTabVariants variants) {
                    variants.creativeTabStacks(itemDisplayParameters.holders()).forEach(output::accept);
                    continue;
                }
                output.accept(item);
            }
        }
    }
}

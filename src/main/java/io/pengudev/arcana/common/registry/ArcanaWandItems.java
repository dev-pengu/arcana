package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.item.CapItem;
import io.pengudev.arcana.common.item.CastingDeviceItem;
import io.pengudev.arcana.common.item.CoreItem;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceType;

import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

/**
 * Casting devices and the items of Arcana's {@linkplain ArcanaParts parts}. A device's model is the
 * hand-written {@code arcana:casting_device} model in the mod's resources, not datagen.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaWandItems {

    public static final ItemEntry<CastingDeviceItem> WAND = device(DeviceType.WAND, "Wand");
    public static final ItemEntry<CastingDeviceItem> STAFF = device(DeviceType.STAFF, "Staff");
    public static final ItemEntry<CastingDeviceItem> SCEPTER = device(DeviceType.SCEPTER, "Scepter");

    /** Item icons that don't follow {@code item/<cap>_cap}. */
    private static final Map<Cap, String> CAP_ICONS = Map.of(
            ArcanaParts.IRON, "item_iron_cap",
            ArcanaParts.GOLD, "item_gold_cap",
            ArcanaParts.SILVER, "item_silver_cap",
            ArcanaParts.COPPER, "item_copper_cap",
            ArcanaParts.THAUMIUM, "item_thaumium_cap",
            ArcanaParts.VOID, "item_void_cap",
            ArcanaParts.CRIMSON_CLOTH, "eldritch_cloth_cap",
            // TODO Placeholder icon: the netherite cap has no item texture yet.
            ArcanaParts.NETHERITE, "item_iron_cap");

    /** Wand core icons that don't follow {@code item/<core>_wand_core}. */
    private static final Map<Core, String> CORE_ICONS = Map.of(
            // TODO Placeholder icon: check this is the intended mundane wood core icon.
            ArcanaParts.MUNDANE_WOOD, "wand",
            // TODO Placeholder icon: eucalyptus has no core item texture yet.
            ArcanaParts.EUCALYPTUS, "greatwood_wand_core",
            ArcanaParts.END_ROD, "endrod_wand_core");

    public static final Map<Cap, ItemEntry<CapItem>> CAPS = new LinkedHashMap<>();
    public static final Map<Core, Map<CoreItem.Kind, ItemEntry<CoreItem>>> CORES = new LinkedHashMap<>();

    static {
        for (Cap cap : ArcanaParts.CAPS) {
            String name = cap.id().getPath() + "_cap";
            String icon = CAP_ICONS.getOrDefault(cap, name);
            CAPS.put(cap, REGISTRATE.item(name, properties -> new CapItem(properties, cap))
                    .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/" + icon)))
                    .lang(RegistrateLangProvider.toEnglishName(cap.id().getPath()) + " Cap")
                    .register());
        }
        for (Core core : ArcanaParts.CORES) {
            String icon = CORE_ICONS.getOrDefault(core, core.id().getPath() + "_wand_core");
            Map<CoreItem.Kind, ItemEntry<CoreItem>> kinds = new EnumMap<>(CoreItem.Kind.class);
            for (CoreItem.Kind kind : CoreItem.Kind.values()) {
                // TODO Placeholder icons: staff and gauntlet cores have no item textures yet, so they use the wand
                // core's.
                kinds.put(kind, REGISTRATE
                        .item(core.id().getPath() + "_" + kind.getSuffix(),
                                properties -> new CoreItem(properties, core, kind))
                        .model((ctx, prov) -> prov.handheld(ctx, prov.modLoc("item/" + icon)))
                        .lang(RegistrateLangProvider.toEnglishName(core.id().getPath()) + " " + kind.getEnglishName())
                        .register());
            }
            CORES.put(core, kinds);
        }
    }

    private static ItemEntry<CastingDeviceItem> device(DeviceType type, String englishName) {
        return REGISTRATE.item(type.name(), properties -> new CastingDeviceItem(properties, type))
                .model((ctx, prov) -> {})
                .lang(englishName)
                .register();
    }

    public static void init() {}
}

package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.event.RegisterWandPartsEvent;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.Focus;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Arcana's own casting device parts, with the stats from the design spreadsheet's Wands tab. Kept as
 * constants so their items can be made before the parts are registered.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArcanaParts {

    // Cores: tier, vis storage, difficulty

    // Tier 0
    public static final Core MUNDANE_WOOD = core("mundane_wood", 0, 10, 1, "wood_wand", "wood_wand");
    // Tier 1
    public static final Core GREATWOOD = new Core(Constants.resource("greatwood"), 1, 25, 2);
    public static final Core DAIR = new Core(Constants.resource("dair"), 1, 10, 5);
    public static final Core HAWTHORN = new Core(Constants.resource("hawthorn"), 1, 30, 3);
    // TODO Placeholder textures: eucalyptus has no core model or vis meter texture yet, so it uses greatwood's.
    public static final Core EUCALYPTUS = core("eucalyptus", 1, 50, 1, "greatwood_wand", "greatwood_wand");
    // Tier 2
    public static final Core SILVERWOOD = new Core(Constants.resource("silverwood"), 2, 120, 10);
    public static final Core SUGAR_CANE = core("sugar_cane", 2, 100, 7, "cane_wand", "sugar_cane_wand");
    public static final Core ICE = new Core(Constants.resource("ice"), 2, 100, 7);
    public static final Core BLAZE = new Core(Constants.resource("blaze"), 2, 100, 7);
    public static final Core OBSIDIAN = new Core(Constants.resource("obsidian"), 2, 100, 7);
    public static final Core ARCANE_STONE = core("arcane_stone", 2, 100, 7, "stone_wand", "stone_wand");
    public static final Core BONE = new Core(Constants.resource("bone"), 2, 100, 7);
    // Tier 3
    public static final Core ARCANIUM = new Core(Constants.resource("arcanium"), 3, 150, 10);
    public static final Core MECHANICAL = new Core(Constants.resource("mechanical"), 3, 125, 15);
    public static final Core TAINTED = new Core(Constants.resource("tainted"), 3, 200, 30);
    public static final Core ELDRITCH = new Core(Constants.resource("eldritch"), 3, 250, 30);
    // Other
    // TODO Placeholder stats: clay is creative only and should have infinite vis, which comes with vis storage.
    public static final Core CLAY = core("clay", 3, 1000, 100, "creative_wand", "clay_wand");
    public static final Core END_ROD = core("end_rod", 3, 225, 15, "end_rod_wand", "endrod_wand");

    // Caps: tier, vis storage, complexity

    // Tier 0
    public static final Cap IRON = new Cap(Constants.resource("iron"), 0, 10, 3);
    // Tier 1
    public static final Cap GOLD = new Cap(Constants.resource("gold"), 1, 25, 15);
    public static final Cap SILVER = new Cap(Constants.resource("silver"), 1, 0, 75);
    public static final Cap COPPER = new Cap(Constants.resource("copper"), 1, 15, 5);
    public static final Cap LEATHER = new Cap(Constants.resource("leather"), 1, 50, 30);
    // Tier 2
    public static final Cap THAUMIUM = new Cap(Constants.resource("thaumium"), 2, 50, 25);
    public static final Cap BAMBOO = new Cap(Constants.resource("bamboo"), 2, 50, 30);
    public static final Cap PRISMARINE = new Cap(Constants.resource("prismarine"), 2, 50, 30);
    public static final Cap QUARTZ = new Cap(Constants.resource("quartz"), 2, 50, 30);
    public static final Cap AMBER = new Cap(Constants.resource("amber"), 2, 50, 30);
    public static final Cap HONEY = new Cap(Constants.resource("honey"), 2, 50, 30);
    // Tier 3
    public static final Cap NETHERITE = new Cap(Constants.resource("netherite"), 3, 65, 40);
    public static final Cap MECHANICAL_CAP = new Cap(Constants.resource("mechanical"), 3, 60, 40);
    public static final Cap VOID = new Cap(Constants.resource("void"), 3, 75, 45);
    public static final Cap CRIMSON_CLOTH = new Cap(Constants.resource("crimson_cloth"), 3, 70, 50, caps("cloth_cap"));
    // Other
    // TODO Placeholder stats: the clay cap is creative only and should stop vis draining, which comes with vis storage.
    public static final Cap CLAY_CAP = new Cap(Constants.resource("clay"), 3, 1000, 100, caps("creative_cap"));
    public static final Cap SHULKER = new Cap(Constants.resource("shulker"), 3, 0, 35);

    // Foci

    public static final Focus WAND_FOCUS = new Focus(Constants.resource("wand_focus"));

    public static final List<Core> CORES = List.of(MUNDANE_WOOD, GREATWOOD, DAIR, HAWTHORN, EUCALYPTUS,
            SILVERWOOD, SUGAR_CANE, ICE, BLAZE, OBSIDIAN, ARCANE_STONE, BONE,
            ARCANIUM, MECHANICAL, TAINTED, ELDRITCH, CLAY, END_ROD);

    public static final List<Cap> CAPS = List.of(IRON, GOLD, SILVER, COPPER, LEATHER,
            THAUMIUM, BAMBOO, PRISMARINE, QUARTZ, AMBER, HONEY,
            NETHERITE, MECHANICAL_CAP, VOID, CRIMSON_CLOTH, CLAY_CAP, SHULKER);

    public static final List<Focus> FOCI = List.of(WAND_FOCUS);

    @SubscribeEvent
    public static void register(RegisterWandPartsEvent event) {
        CORES.forEach(event::register);
        CAPS.forEach(event::register);
        FOCI.forEach(event::register);
    }

    /** A core whose model texture and vis meter don't follow the default names. */
    private static Core core(String name, int tier, int visStorage, int difficulty, String texture, String hud) {
        return new Core(Constants.resource(name), tier, visStorage, difficulty,
                Constants.resource("models/wands/materials/" + texture),
                Constants.resource("textures/gui/hud/wand/core/" + hud + ".png"));
    }

    private static ResourceLocation caps(String texture) {
        return Constants.resource("models/wands/caps/" + texture);
    }
}

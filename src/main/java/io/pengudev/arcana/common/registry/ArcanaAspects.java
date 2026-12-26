package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectTextures;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.aspect.AspectApiImpl;
import io.pengudev.arcana.common.aspect.CombinationAspect;
import io.pengudev.arcana.common.aspect.PrimalAspect;
import io.pengudev.arcana.common.aspect.TickingCombinationAspect;
import io.pengudev.arcana.taint.GooForm;

import it.unimi.dsi.fastutil.Pair;

public class ArcanaAspects {

    // ---------------------------------------------------------------------------------
    // Primal Aspects
    // ---------------------------------------------------------------------------------
    public static final PrimalAspect EMPTY = register("empty",
            new PrimalAspect(ColorRange.create(0x0, 0x0, 0x0, 0x0, 0x0)),
            new AspectTextures(Constants.resource("textures/aspect/paper/paper_empty.png"),
                    Constants.resource("textures/aspect/paper/paper_empty.png")));
    public static final PrimalAspect DUMMY = register("dummy",
            new PrimalAspect(ColorRange.create(0x0, 0x0, 0x0, 0x0, 0x0)),
            new AspectTextures(Constants.resource("textures/aspect/dummy.png"),
                    Constants.resource("textures/aspect/dummy.png")));

    public static final PrimalAspect AIR = register("air",
            new PrimalAspect(ColorRange.create(0x7c554b, 0xa7846a, 0xe8d2a0, 0xf4f0c4, 0xfdffe5)),
            AspectTextures.standardPrimal(Constants.MOD_ID, "air"));
    public static final PrimalAspect CHAOS = register("chaos",
            new PrimalAspect(ColorRange.create(0x90909, 0x1e1e1f, 0x4d4d4d, 0x757377, 0x9a979c)),
            AspectTextures.standardPrimal(Constants.MOD_ID, "chaos"));
    public static final PrimalAspect FIRE = register("fire",
            new PrimalAspect(ColorRange.create(0x972015, 0xd73d21, 0xed8a50, 0xf2c66c, 0xf4f2c6)),
            AspectTextures.standardPrimal(Constants.MOD_ID, "fire"));
    public static final PrimalAspect EARTH = register("earth",
            new PrimalAspect(ColorRange.create(0x1d6861, 0x2ba24e, 0x58dd5f, 0xb4f87e, 0xfdffe5), GooForm.LIQUID),
            AspectTextures.standardPrimal(Constants.MOD_ID, "earth"));
    public static final PrimalAspect ORDER = register("order",
            new PrimalAspect(ColorRange.create(0x6a686c, 0x9a979c, 0xb7b7b7, 0xd9d9d4, 0xfefff7)),
            AspectTextures.standardPrimal(Constants.MOD_ID, "order"));
    public static final PrimalAspect WATER = register("water",
            new PrimalAspect(ColorRange.create(0x26317c, 0x4b6fb0, 0x4aaed6, 0xa0e2cb, 0xefeee6), GooForm.LIQUID),
            AspectTextures.standardPrimal(Constants.MOD_ID, "water"));

    // ---------------------------------------------------------------------------------
    // Combination Aspects
    // ---------------------------------------------------------------------------------
    public static final CombinationAspect ICE = register("ice",
            new CombinationAspect(ColorRange.create(0x678ab4, 0x94c1e0, 0xadddeb, 0xd3f6fb, 0xfafbfb),
                    Pair.of(() -> FIRE, () -> CHAOS)));
    public static final CombinationAspect LIGHT = register("light",
            new CombinationAspect(ColorRange.create(0xd6ae9e, 0xedd6c0, 0xfdf1dd, 0xffffff, 0xffffff),
                    Pair.of(() -> FIRE, () -> AIR)));
    public static final CombinationAspect MOVEMENT = register("movement",
            new CombinationAspect(ColorRange.create(0x716468, 0x918a8a, 0xab9a96, 0xd0b9ac, 0xe6d3c0),
                    Pair.of(() -> ORDER, () -> AIR)));
    public static final CombinationAspect EXCHANGE = register("exchange",
            new CombinationAspect(ColorRange.create(0x78155d, 0xc22563, 0xe22d49, 0xeb9164, 0xf6cc8a),
                    Pair.of(() -> ORDER, () -> CHAOS)));
    public static final CombinationAspect STRENGTH = register("strength",
            new CombinationAspect(ColorRange.create(0x251c53, 0x2f3480, 0x2f5d95, 0x447ea7, 0x5aa8bb),
                    Pair.of(() -> EARTH, () -> FIRE)));
    public static final CombinationAspect WIND = register("wind",
            new CombinationAspect(ColorRange.create(0x5d5f71, 0x888599, 0x9ea0bd, 0xccd0df, 0xfffde8),
                    Pair.of(() -> AIR, () -> WATER)));
    public static final CombinationAspect VACUUM = register("vacuum",
            new CombinationAspect(ColorRange.create(0x1a1a26, 0x1a1a26, 0x1a1a26, 0x262036, 0x2e2c4b),
                    Pair.of(() -> AIR, () -> CHAOS)));
    public static final CombinationAspect VENOM = register("venom",
            new CombinationAspect(ColorRange.create(0xa0812, 0x1d1429, 0x2c223f, 0x2f3953, 0x36685d),
                    Pair.of(() -> WATER, () -> CHAOS)));
    public static final CombinationAspect LIFE = register("life",
            new CombinationAspect(ColorRange.create(0x712269, 0x883462, 0xb21f4e, 0xd2243a, 0xe2422a),
                    Pair.of(() -> WATER, () -> EARTH)));
    public static final CombinationAspect CRYSTAL = register("crystal",
            new CombinationAspect(ColorRange.create(0x505fbe, 0x6aa5d6, 0x90cfed, 0xbeedf6, 0xffffff),
                    Pair.of(() -> ORDER, () -> EARTH)));

    public static final CombinationAspect OVERWORLD = register("overworld",
            new CombinationAspect(ColorRange.create(0x261e1d, 0x3d312c, 0x544c3e, 0x677841, 0x6dac4c),
                    Pair.of(() -> LIGHT, () -> LIFE)));
    public static final CombinationAspect BEAST = register("beast",
            new CombinationAspect(ColorRange.create(0x5a1925, 0x87332d, 0x9c533f, 0xb27357, 0xd09c6b),
                    Pair.of(() -> MOVEMENT, () -> LIFE)));
    public static final CombinationAspect PLANT = register("plant",
            new CombinationAspect(ColorRange.create(0x30a01d, 0x95e92e, 0xcaf464, 0xeef88d, 0xf7f8e6),
                    Pair.of(() -> EARTH, () -> LIFE)));
    public static final CombinationAspect JOURNEY = register("journey",
            new CombinationAspect(ColorRange.create(0x8a2723, 0xb46147, 0xc69876, 0xd6b68a, 0xe8d2a0),
                    Pair.of(() -> EARTH, () -> MOVEMENT)));
    public static final CombinationAspect SLIME = register("slime",
            new CombinationAspect(ColorRange.create(0x438844, 0x5eb06b, 0x79d473, 0xc9f181, 0xfbffe5),
                    Pair.of(() -> WATER, () -> LIFE)));
    public static final CombinationAspect METAL = register("metal",
            new CombinationAspect(ColorRange.create(0x3a383b, 0x504d51, 0x6e6a6f, 0x97939a, 0xb7b5c2),
                    Pair.of(() -> EARTH, () -> CRYSTAL)));
    public static final CombinationAspect DEATH = register("death",
            new CombinationAspect(ColorRange.create(0xb0b10, 0x1e1b28, 0x2c2438, 0x3f354a, 0x644d6a),
                    Pair.of(() -> LIFE, () -> CHAOS)));
    public static final CombinationAspect MANA = register("mana",
            new CombinationAspect(ColorRange.create(0x400e6f, 0x8d1ca9, 0xc21ec7, 0xe242b3, 0xf881d6),
                    Pair.of(() -> STRENGTH, () -> VACUUM)));
    public static final CombinationAspect DARKNESS = register("darkness",
            new CombinationAspect(ColorRange.create(0x0, 0x0, 0x0, 0x0, 0x0),
                    Pair.of(() -> LIGHT, () -> VACUUM)));
    public static final CombinationAspect IMPRISON = register("imprison",
            new CombinationAspect(ColorRange.create(0x131214, 0x292629, 0x51464c, 0x756168, 0x907b7e),
                    Pair.of(() -> MOVEMENT, () -> CHAOS)));
    public static final CombinationAspect FLIGHT = register("flight",
            new CombinationAspect(ColorRange.create(0x656d79, 0xa8b6bd, 0xbed1d4, 0xdee9e8, 0xffffff),
                    Pair.of(() -> AIR, () -> MOVEMENT)));

    public static final CombinationAspect ENDER = register("ender",
            new CombinationAspect(ColorRange.create(0x8080b, 0x1a1a26, 0x262036, 0x4d374b, 0x902d79),
                    Pair.of(() -> VACUUM, () -> DARKNESS)));
    public static final CombinationAspect ENERGY = register("energy",
            new CombinationAspect(ColorRange.create(0x411016, 0x681230, 0x971227, 0xb22053, 0xcf438f),
                    Pair.of(() -> ORDER, () -> FIRE)));
    public static final CombinationAspect TREE = register("tree",
            new CombinationAspect(ColorRange.create(0x462635, 0x5d303b, 0x783b41, 0x955549, 0xb06756),
                    Pair.of(() -> AIR, () -> PLANT)));
    public static final CombinationAspect AURA = register("aura",
            new CombinationAspect(ColorRange.create(0x456978, 0x699fa7, 0x82c7bd, 0xa0e2cb, 0xefeee6),
                    Pair.of(() -> AIR, () -> MANA)));
    public static final CombinationAspect FLESH = register("flesh",
            new CombinationAspect(ColorRange.create(0x3b1531, 0x5a1e3f, 0x71263e, 0xa9404d, 0xbe6e5b),
                    Pair.of(() -> BEAST, () -> DEATH)));
    public static final CombinationAspect UNDEAD = register("undead",
            new CombinationAspect(ColorRange.create(0x16261e, 0x1f4d27, 0x396c28, 0x6d8e37, 0xb9c450),
                    Pair.of(() -> MOVEMENT, () -> DEATH)));
    public static final CombinationAspect SPIRIT = register("spirit",
            new CombinationAspect(ColorRange.create(0x56638c, 0x688aa3, 0x8dc4cf, 0xc1f4ea, 0xf3ffff),
                    Pair.of(() -> LIFE, () -> DEATH)));

    public static final CombinationAspect SENSES = register("senses",
            new CombinationAspect(ColorRange.create(0x38258e, 0x3f4dbb, 0x5374cf, 0x73b0f2, 0xa2dff6),
                    Pair.of(() -> AIR, () -> SPIRIT)));
    public static final CombinationAspect MIND = register("mind",
            new CombinationAspect(ColorRange.create(0x116d95, 0x14cbcb, 0x33e9ce, 0x74fab8, 0xd3fbd2),
                    Pair.of(() -> FIRE, () -> SPIRIT)));
    public static final CombinationAspect NETHER = register("nether",
            new CombinationAspect(ColorRange.create(0x141229, 0x251b42, 0x481d5c, 0x631d6f, 0x911f8d),
                    Pair.of(() -> FIRE, () -> MANA)));

    // TODO: add tick handler
    public static final TickingCombinationAspect TAINT = register("taint",
            new TickingCombinationAspect(ColorRange.create(0x231638, 0x4e2c5c, 0x6e3877, 0x903e8e, 0xa95aa0),
                    Pair.of(() -> MANA, () -> CHAOS), (obj) -> {}));
    public static final CombinationAspect CREATION = register("creation",
            new CombinationAspect(ColorRange.create(0x0, 0x0, 0x0, 0x0, 0x0),
                    Pair.of(() -> MIND, () -> SENSES)));

    public static final CombinationAspect TOOL = register("tool",
            new CombinationAspect(ColorRange.create(0x27223d, 0x373556, 0x41487c, 0x4c6497, 0x608eb4),
                    Pair.of(() -> CREATION, () -> ORDER)));
    public static final CombinationAspect SEEDS = register("seeds",
            new CombinationAspect(ColorRange.create(0x4f5c22, 0x7a7927, 0x8d9135, 0xab983d, 0xc2bd59),
                    Pair.of(() -> CREATION, () -> PLANT)));
    public static final CombinationAspect MINING = register("mining",
            new CombinationAspect(ColorRange.create(0xae6658, 0xd09367, 0xe9bf7c, 0xfaeaa8, 0xfafbd4),
                    Pair.of(() -> CREATION, () -> EARTH)));

    public static final CombinationAspect CRAFTING = register("crafting",
            new CombinationAspect(ColorRange.create(0x381627, 0x5a2835, 0x804246, 0xa25f52, 0xb2826b),
                    Pair.of(() -> EXCHANGE, () -> TOOL)));
    public static final CombinationAspect ELDRITCH = register("eldritch",
            new CombinationAspect(ColorRange.create(0x6a0627, 0xa70d29, 0xc71a14, 0xe65a2d, 0xf2af67),
                    Pair.of(() -> MIND, () -> TAINT)));
    public static final CombinationAspect MACHINE = register("machine",
            new CombinationAspect(ColorRange.create(0xd0d1b, 0x201a34, 0x2a2b56, 0x404e6f, 0x52677e),
                    Pair.of(() -> MOVEMENT, () -> TOOL)));
    public static final CombinationAspect HARVEST = register("harvest",
            new CombinationAspect(ColorRange.create(0x256d6f, 0x35937b, 0x46b489, 0x54dd78, 0x8af17f),
                    Pair.of(() -> SEEDS, () -> TOOL)));
    public static final CombinationAspect FABRIC = register("fabric",
            new CombinationAspect(ColorRange.create(0x372961, 0x5b3781, 0x7e469e, 0xae59b7, 0xd284cd),
                    Pair.of(() -> BEAST, () -> TOOL)));
    public static final CombinationAspect WEAPON = register("weapon",
            new CombinationAspect(ColorRange.create(0x6a1445, 0x911b41, 0xb71831, 0xd94023, 0xf67c30),
                    Pair.of(() -> FIRE, () -> TOOL)));
    public static final CombinationAspect ARMOUR = register("armour",
            new CombinationAspect(ColorRange.create(0x4a456f, 0x685683, 0x7a71b4, 0xa589cb, 0xd0b5e0),
                    Pair.of(() -> EARTH, () -> TOOL)));
    public static final CombinationAspect HUMAN = register("human",
            new CombinationAspect(ColorRange.create(0x160a0e, 0x261215, 0x3b211a, 0x513928, 0x6a4f33),
                    Pair.of(() -> BEAST, () -> MIND)));

    public static final CombinationAspect LUST = register("lust",
            new CombinationAspect(ColorRange.create(0x460742, 0x780b55, 0xd00970, 0xfb1772, 0xfba2b2),
                    Pair.of(() -> HUMAN, () -> FLESH), true));
    public static final CombinationAspect SLOTH = register("sloth",
            new CombinationAspect(ColorRange.create(0xc365d, 0xd5f7e, 0x2699a9, 0x3dcbcb, 0x5cede0),
                    Pair.of(() -> HUMAN, () -> IMPRISON), true));
    public static final CombinationAspect GLUTTONY = register("gluttony",
            new CombinationAspect(ColorRange.create(0x4b0a14, 0x811811, 0xb23a13, 0xd26821, 0xe9ad32),
                    Pair.of(() -> HUMAN, () -> VACUUM), true));
    public static final CombinationAspect WRATH = register("wrath",
            new CombinationAspect(ColorRange.create(0x5a0b3d, 0x8e0f3e, 0xc61626, 0xed1507, 0xffbe8d),
                    Pair.of(() -> HUMAN, () -> WEAPON), true));
    public static final CombinationAspect ENVY = register("envy",
            new CombinationAspect(ColorRange.create(0x160c20, 0x391848, 0x52215d, 0x6e2b71, 0x9c3394),
                    Pair.of(() -> HUMAN, () -> SENSES), true));
    public static final CombinationAspect PRIDE = register("pride",
            new CombinationAspect(ColorRange.create(0x227748, 0x2da23a, 0x88ed6a, 0xc1fb99, 0xf4fad5),
                    Pair.of(() -> HUMAN, () -> FABRIC), true));
    public static final CombinationAspect GREED = register("greed",
            new CombinationAspect(ColorRange.create(0xa94f0d, 0xd08713, 0xefcc25, 0xf4f62d, 0xfdffe2),
                    Pair.of(() -> HUMAN, () -> METAL), true));

    public static final CombinationAspect WEATHER = register("weather",
            new CombinationAspect(ColorRange.create(0x161b28, 0x34405a, 0x52668a, 0x7f9bc0, 0xc4d8ef),
                    Pair.of(() -> AIR, () -> VACUUM)));
    public static final CombinationAspect HUNGER = register("hunger",
            new CombinationAspect(ColorRange.create(0x24140a, 0x6b4219, 0x9c6a2a, 0xc79a4a, 0xe8cf8a),
                    Pair.of(() -> LIFE, () -> VACUUM)));
    public static final CombinationAspect BEGINNING = register("beginning",
            new CombinationAspect(ColorRange.create(0x140c2e, 0x4f3c8c, 0x8a6fd0, 0xc5b0f0, 0xf5effd),
                    Pair.of(() -> VACUUM, () -> MOVEMENT)));
    public static final CombinationAspect RADIATION = register("radiation",
            new CombinationAspect(ColorRange.create(0x1b2608, 0x4f6e10, 0x86b81a, 0xc4e83a, 0xf2ffa0),
                    Pair.of(() -> LIGHT, () -> ENERGY)));
    public static final CombinationAspect HEAL = register("heal",
            new CombinationAspect(ColorRange.create(0x0b2e24, 0x1f8a63, 0x3fc48a, 0x8ae8b8, 0xdcfff0),
                    Pair.of(() -> LIFE, () -> ORDER)));
    public static final CombinationAspect TIME = register("time",
            new CombinationAspect(ColorRange.create(0x241a30, 0x5e4a72, 0x8a76a0, 0xbcaed0, 0xece4f6),
                    Pair.of(() -> VACUUM, () -> ORDER)));
    public static final CombinationAspect STAR = register("star",
            new CombinationAspect(ColorRange.create(0x4a3008, 0xb08420, 0xf0c840, 0xfff090, 0xffffe8),
                    Pair.of(() -> LIGHT, () -> BEGINNING)));
    public static final CombinationAspect CELESTIAL = register("celestial",
            new CombinationAspect(ColorRange.create(0x07051a, 0x1f1a52, 0x3a3590, 0x6a6ad0, 0xb0b8f5),
                    Pair.of(() -> CRYSTAL, () -> METAL)));
    public static final CombinationAspect MAGNETISM = register("magnetism",
            new CombinationAspect(ColorRange.create(0x2a0a0e, 0x7a1a22, 0xb8323a, 0xd8727a, 0xf0c0c0),
                    Pair.of(() -> METAL, () -> JOURNEY)));
    public static final CombinationAspect EQUALITY = register("equality",
            new CombinationAspect(ColorRange.create(0x16282e, 0x3d6b78, 0x5e9eaa, 0x98d0d4, 0xe0f6f4),
                    Pair.of(() -> MIND, () -> ORDER)));
    public static final CombinationAspect GLORY = register("glory",
            new CombinationAspect(ColorRange.create(0x3a1004, 0x9a3a0c, 0xd8721a, 0xf4b040, 0xfde6a0),
                    Pair.of(() -> HUMAN, () -> JOURNEY)));
    public static final CombinationAspect APOCALYPSE = register("apocalypse",
            new CombinationAspect(ColorRange.create(0x0c0505, 0x3a0e0e, 0x6e1a10, 0xa8401a, 0xe08a3a),
                    Pair.of(() -> ENDER, () -> GREED)));
    public static final CombinationAspect ELECTRICITY = register("electricity",
            new CombinationAspect(ColorRange.create(0x0e1640, 0x2a5ac0, 0x40a8f0, 0x9ee8ff, 0xf8ffd0),
                    Pair.of(() -> MACHINE, () -> ENERGY)));
    public static final CombinationAspect BOOTS = register("boots",
            new CombinationAspect(ColorRange.create(0x1a0e08, 0x553222, 0x7f5236, 0xa97a52, 0xd8b088),
                    Pair.of(() -> JOURNEY, () -> ARMOUR)));

    public static void init() {}

    private static <T extends Aspect> T register(String name, T aspect) {
        return register(name, aspect, AspectTextures.standard(Constants.MOD_ID, name));
    }

    private static <T extends Aspect> T register(String name, T aspect, AspectTextures textures) {
        return AspectApiImpl.INSTANCE.register(Constants.resource(name), aspect, textures);
    }
}

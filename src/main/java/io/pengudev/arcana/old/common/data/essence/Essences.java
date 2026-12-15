// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.common.data.essence;
//
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.essence.Essence;
// import io.pengudev.arcana.api.registry.ArcanaRegistries;
// import net.minecraft.ChatFormatting;
//
// public class Essences {
//
// // Primal Essences
// public static Essence AIR;
// public static Essence EARTH;
// public static Essence FIRE;
// public static Essence WATER;
// public static Essence ORDER;
// public static Essence ENTROPY;
// // Compound Essences
// public static Essence STORM;
// public static Essence LIGHT;
// public static Essence ICE;
// public static Essence MOTION;
// public static Essence VOID;
// public static Essence LIFE;
// public static Essence DEATH;
// public static Essence SLIME;
// public static Essence TREE;
// public static Essence METAL;
// public static Essence BEAST;
// public static Essence BODY;
// public static Essence UNDEAD;
// public static Essence SOUL;
// public static Essence POISON;
// public static Essence CORRUPTION;
// public static Essence ENERGY;
// public static Essence EXCHANGE;
// public static Essence MAGIC;
// public static Essence AURA;
// public static Essence ALIEN;
// public static Essence DARKNESS;
// public static Essence FLIGHT;
// public static Essence PLANT;
// public static Essence TOOL;
// public static Essence HUMAN;
// public static Essence CRAFT;
// public static Essence MACHINE;
// public static Essence BINDING;
// public static Essence MIND;
// public static Essence SENSES;
// public static Essence AVERSION;
// public static Essence WARDING;
// public static Essence DESIRE;
// public static Essence ALCHEMY;
// public static Essence GLASS;
// public static Essence HUNGER;
// public static Essence FROST;
// public static Essence TIME;
// public static Essence SOUND;
// public static Essence PLEASURE;
// public static Essence JOURNEY;
// public static Essence MEMORY;
// public static Essence SKY;
// public static Essence HELLFIRE;
// public static Essence WISDOM;
// public static Essence AID;
// public static Essence WAR;
// public static Essence PEACE;
// public static Essence SLEEP;
// public static Essence WILL;
// public static Essence LUCK;
// public static Essence CRYSTAL;
// public static Essence SHADOW;
// public static Essence HEAL;
// public static Essence FARM;
// public static Essence MINE;
// public static Essence HARVEST;
// public static Essence WEAPON;
// public static Essence ARMOR;
// public static Essence CLOTH;
// public static Essence PRIDE;
// public static Essence GREED;
// public static Essence WRATH;
// public static Essence ENVY;
// public static Essence LUST;
// public static Essence GLUTTONY;
// public static Essence SLOTH;
//
// public static void init() {
// AIR = essence("aer", 0xf7f143, ChatFormatting.YELLOW);
// EARTH = essence("terra", 0x099417, ChatFormatting.GREEN);
// FIRE = essence("ignis", 0xeb3c07, ChatFormatting.RED);
// WATER = essence("aqua", 0x07d2ed, ChatFormatting.BLUE);
// ORDER = essence("ordo", 0xcfd1d1, ChatFormatting.WHITE);
// ENTROPY = essence("perditio", 0x424242, ChatFormatting.GRAY);
//
// STORM = essence("tempestas", 0x919090, ChatFormatting.DARK_GRAY, AIR, WATER);
// LIGHT = essence ("lux", 0xf5f389, ChatFormatting.YELLOW, FIRE, AIR);
// ICE = essence("glacies", 0xdefaf9, ChatFormatting.AQUA, WATER, ENTROPY);
// MOTION = essence("motus", 0xded3e8, ChatFormatting.WHITE, AIR, ORDER);
// VOID = essence("vacuos", 0x4b464f, ChatFormatting.BLACK, AIR, ENTROPY);
// LIFE = essence("victus", 0x9c0702, ChatFormatting.RED, WATER, EARTH);
// DEATH = essence("mortuus", 0x484152, ChatFormatting.RED, LIFE, ENTROPY);
// SLIME = essence("limus", 0x0ffa3a, ChatFormatting.GREEN, WATER, LIFE);
// TREE = essence("arbor", 0x026b15, ChatFormatting.GREEN, LIFE, EARTH);
// METAL = essence("metallum", 0x292f40, ChatFormatting.BLUE, EARTH, ORDER);
// BEAST = essence("bestia", 0x422f16, ChatFormatting.RED, MOTION, LIFE);
// BODY = essence("corpus", 0xbf4590, ChatFormatting.WHITE, BEAST, DEATH);
// UNDEAD = essence("exanimis", 0x262e26, ChatFormatting.BLACK, MOTION, DEATH);
// SOUL = essence("spiritus", 0xecd7fa, ChatFormatting.LIGHT_PURPLE, LIFE, DEATH);
// POISON = essence("venenum", 0x46f740, ChatFormatting.DARK_GREEN, WATER, ENTROPY);
// ENERGY = essence("potestas", 0x8ef5ec, ChatFormatting.YELLOW, ORDER, FIRE);
// MAGIC = essence("magicae", 0x5b55ad, ChatFormatting.BLUE, VOID, ENERGY);
// CORRUPTION = essence("corruptio", 0x240747, ChatFormatting.DARK_PURPLE, MAGIC, ENTROPY);
// EXCHANGE = essence("permutatio", 0x223623, ChatFormatting.YELLOW, ENTROPY, ORDER);
// AURA = essence("auram", 0xa76cc4, ChatFormatting.BLUE, MAGIC, AIR);
// DARKNESS = essence("tenebrae", 0x262526, ChatFormatting.BLACK, LIGHT, VOID);
// ALIEN = essence("alienus", 0x231b29, ChatFormatting.DARK_PURPLE, VOID, DARKNESS);
// FLIGHT = essence("volatus", 0xeaebe6, ChatFormatting.YELLOW, AIR, MOTION);
// PLANT = essence("herba", 0x015c06, ChatFormatting.DARK_GREEN, EARTH, LIFE);
// TOOL = essence("instrumentum", 0x687a8c, ChatFormatting.DARK_BLUE, HUMAN, ORDER);
// MIND = essence("cognito", 0xf7c6f7, ChatFormatting.LIGHT_PURPLE, SOUL, FIRE);
// SENSES = essence("sensus", 0xa6dff5, ChatFormatting.LIGHT_PURPLE, AIR, SOUL);
// HUMAN = essence("humanus", 0xfae9d4, ChatFormatting.YELLOW, BEAST, MIND);
// CRAFT = essence("fabrico", 0x09542a, ChatFormatting.DARK_BLUE, TOOL, HUMAN);
// MACHINE = essence("machina", 0x6e6a7d, ChatFormatting.WHITE, TOOL, MOTION);
// BINDING = essence("vinculum", 0x6f6875, ChatFormatting.DARK_PURPLE, MOTION, ENTROPY);
// AVERSION = essence("aversio", 0xa09da3, ChatFormatting.DARK_PURPLE, SOUL, ENTROPY);
// WARDING = essence("praemunio", 0x9da3a0, ChatFormatting.DARK_PURPLE, SOUL, EARTH);
// DESIRE = essence("desiderium", 0x92909e, ChatFormatting.DARK_PURPLE, SOUL, VOID);
// ALCHEMY = essence("alkimia", 0x1e1840, ChatFormatting.BLUE, MAGIC, CRAFT);
// GLASS = essence("vitreus", 0xe2e1e8, ChatFormatting.WHITE, EARTH, FIRE);
// HUNGER = essence("fames", 0x4a0305, ChatFormatting.DARK_RED, LIFE, VOID);
// PLEASURE = essence("voluptas", 0x45013f, ChatFormatting.LIGHT_PURPLE, BODY, DESIRE);
// FROST = essence("gelu", 0x5ecff7, ChatFormatting.DARK_AQUA, ICE, AIR);
// TIME = essence("tempus", 0x0a3df5, ChatFormatting.YELLOW, VOID, ORDER);
// SOUND = essence("sonus", 0xf0e875, ChatFormatting.YELLOW, AIR, SENSES);
// JOURNEY = essence("iter", 0x8a3f30, ChatFormatting.YELLOW, MOTION, EARTH);
// MEMORY = essence("memoria", 0xba99e8, ChatFormatting.LIGHT_PURPLE, MIND, TIME);
// SKY = essence("caelum", 0xccf1ff, ChatFormatting.AQUA, AIR, LIGHT);
// HELLFIRE = essence("infernus", 0xff0004, ChatFormatting.DARK_RED, FIRE, ENTROPY);
// AID = essence("auxilium", 0xe82a2d, ChatFormatting.RED, MAGIC, LIFE);
// WISDOM = essence("sapientia", 0x6475e8, ChatFormatting.YELLOW, MIND, SOUL);
// WAR = essence("bellum", 0x821151, ChatFormatting.DARK_RED, TOOL, HELLFIRE);
// PEACE = essence("pax", 0x4e7ac7, ChatFormatting.LIGHT_PURPLE, ORDER, SOUL);
// SLEEP = essence("somnus", 0x031b45, ChatFormatting.LIGHT_PURPLE, VOID, BODY);
// WILL = essence("animus", 0xebeef2, ChatFormatting.LIGHT_PURPLE, MIND, ENERGY);
// LUCK = essence("fortuna", 0xb39f22, ChatFormatting.LIGHT_PURPLE, EXCHANGE, AURA);
// CRYSTAL = essence("crystallum", 0xd4e5fa, ChatFormatting.DARK_AQUA, GLASS, ORDER);
// SHADOW = essence("umbra", 0x140d2b, ChatFormatting.BLACK, DARKNESS, VOID);
// HEAL = essence("sano", 0xfa394a, ChatFormatting.RED, LIFE, ORDER);
// FARM = essence("agricolor", 0xa89f88, ChatFormatting.DARK_GREEN, PLANT, HUMAN);
// MINE = essence("perfodio", 0x92b5d6, ChatFormatting.BLUE, HUMAN, EARTH);
// HARVEST = essence("meto", 0x85744a, ChatFormatting.DARK_GREEN, FARM, TOOL);
// WEAPON = essence("telum", 0x4d0a19, ChatFormatting.BLUE, TOOL, FIRE);
// ARMOR = essence("tutamen", 0x0a284d, ChatFormatting.BLUE, TOOL, EARTH);
// CLOTH = essence("pannus", 0xf7e1bc, ChatFormatting.WHITE, TOOL, BEAST);
//
// PRIDE = essence("superbia", 0x42000b, ChatFormatting.DARK_RED, SOUL, AVERSION);
// GREED = essence("avaritia", 0xc2b115, ChatFormatting.DARK_RED, DESIRE, METAL);
// LUST = essence("luxuria", 0x791991, ChatFormatting.DARK_RED, BODY, PLEASURE);
// ENVY = essence("invidia", 0x0b3013, ChatFormatting.DARK_RED, SENSES, AVERSION);
// GLUTTONY = essence("gula", 0xcf5606, ChatFormatting.DARK_RED, HUNGER, BODY);
// WRATH = essence("ira", 0xa80513, ChatFormatting.DARK_RED, FIRE, WAR);
// SLOTH = essence("acedia", 0x8aafde, ChatFormatting.DARK_RED, VOID, SLEEP);
// }
//
// private static Essence essence(String name, int color, ChatFormatting chatFormatting, Essence... components) {
// Essence essence = new Essence(name, color, chatFormatting, ArcanaMod.rl("textures/essences/%s.png".formatted(name)),
// components);
// ArcanaRegistries.ESSENCE.register(name, essence);
// return essence;
// }
// }

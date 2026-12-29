package io.pengudev.arcana.datagen.handlers;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.arcanum.ArcanumGuiText;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.corruption.CorruptionText;
import io.pengudev.arcana.common.item.CrystalItem;
import io.pengudev.arcana.common.item.EssenceItem;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.item.PhialItem;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.common.item.ScribingText;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaMobEffects;
import io.pengudev.arcana.common.registry.commands.CommandText;
import io.pengudev.arcana.common.research.KnowledgeText;
import io.pengudev.arcana.common.research.trigger.TriggerText;
import io.pengudev.arcana.common.wand.ArcanaDeviceEffects;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.integration.jade.JadeConfig;
import io.pengudev.arcana.integration.probe.ProbeText;
import io.pengudev.arcana.integration.recipeviewer.AlchemyRecipeView;
import io.pengudev.arcana.integration.recipeviewer.ArcaneRecipeView;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerText;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceType;
import io.pengudev.arcana.wand.Focus;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.common.data.LanguageProvider;

import com.tterrag.registrate.providers.RegistrateLangProvider;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class LangHandler {

    public static void init(RegistrateLangProvider provider) {
        for (String[] entry : JadeConfig.ENGLISH) {
            provider.add(entry[0], entry[1]);
        }
        for (ProbeText text : ProbeText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (CommandText text : CommandText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (ScribingText text : ScribingText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (AlchemyText text : AlchemyText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (ScannerText text : ScannerText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (TriggerText text : TriggerText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (CorruptionText text : CorruptionText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (KnowledgeText text : KnowledgeText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        for (WandText text : WandText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        wandPartTranslations(provider);
        provider.addEffect(ArcanaMobEffects.FLUX_FLU, "Flux Flu");
        provider.add("arcana.sounds.arcananodes", "Aura node hums");
        provider.add("arcana.sounds.arcananodesnegative", "Dark aura node hums");
        provider.add("arcana.sounds.arcana_hunger_node", "Hungry node churns");
        provider.add("arcana.sounds.jar_break", "Jar shatters");
        provider.add("arcana.sounds.jar_step", "Footsteps");
        provider.add("arcana.sounds.jar_place", "Jar placed");
        provider.add("curios.identifier.monocle", "Monocle");
        provider.add(EssenceItem.NAMED_KEY, "Essence of %s");
        provider.add(EssenceItem.UNKNOWN_KEY, "Essence of ???");
        provider.add(CrystalItem.NAMED_KEY, "%s Crystal");
        provider.add(CrystalItem.UNKNOWN_KEY, "Unknown Crystal");
        provider.add(PhialItem.NAMED_KEY, "Phial of %s");
        provider.add(JarLabelItem.NAMED_KEY, "%s Jar Label");
        provider.add(JarLabelItem.UNKNOWN_KEY, "Unknown Jar Label");
        provider.add(PhialItem.UNKNOWN_KEY, "Phial of Unknown");
        provider.add("death.attack.arcana.hungry_node", "%1$s was devoured by a hungry node");
        provider.add("death.attack.arcana.hungry_node.player",
                "%1$s was devoured by a hungry node while fighting %2$s");
        for (NodeType type : ArcanaNodeTypes.ALL) {
            provider.add(type.translationKey(), RegistrateLangProvider.toEnglishName(type.id().getPath()));
        }
        for (NodeModifier modifier : NodeModifier.values()) {
            provider.add(modifier.translationKey(), RegistrateLangProvider.toEnglishName(modifier.getSerializedName()));
        }
        for (ArcanumGuiText text : ArcanumGuiText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        // TODO Placeholder research tab, remove when research is added.
        provider.add("arcana.arcanum.tab.basics", "Basics");
        for (RecipeViewerText text : RecipeViewerText.values()) {
            provider.add(text.getTranslationKey(), text.getEnglishText());
        }
        // EMI names categories from "emi.category.<namespace>.<path>"
        provider.add("emi.category.%s.%s".formatted(AspectSource.CATEGORY_ID.getNamespace(),
                AspectSource.CATEGORY_ID.getPath()), RecipeViewerText.ASPECT_SOURCES.getEnglishText());
        provider.add("emi.category.%s.%s".formatted(ArcaneRecipeView.CATEGORY_ID.getNamespace(),
                ArcaneRecipeView.CATEGORY_ID.getPath()), RecipeViewerText.ARCANE_CRAFTING.getEnglishText());
        provider.add("emi.category.%s.%s".formatted(AlchemyRecipeView.CATEGORY_ID.getNamespace(),
                AlchemyRecipeView.CATEGORY_ID.getPath()), RecipeViewerText.ALCHEMY.getEnglishText());
        aspectTranslations(provider);
    }

    private static void wandPartTranslations(RegistrateLangProvider provider) {
        for (DeviceType type : List.of(DeviceType.WAND, DeviceType.STAFF, DeviceType.SCEPTER)) {
            provider.add(type.translationKey(), RegistrateLangProvider.toEnglishName(type.name()));
        }
        for (Cap cap : ArcanaParts.CAPS) {
            provider.add(cap.translationKey(), RegistrateLangProvider.toEnglishName(cap.id().getPath()));
        }
        for (Core core : ArcanaParts.CORES) {
            provider.add(core.translationKey(), RegistrateLangProvider.toEnglishName(core.id().getPath()));
        }
        for (Focus focus : ArcanaParts.FOCI) {
            provider.add(focus.translationKey(), RegistrateLangProvider.toEnglishName(focus.id().getPath()));
        }
        ArcanaDeviceEffects.english().forEach((effect, english) -> provider.add(effect.translationKey(), english));
    }

    private static void aspectTranslations(RegistrateLangProvider provider) {
        aspectTranslation(provider, ArcanaAspects.EMPTY, "empty");
        aspectTranslation(provider, ArcanaAspects.DUMMY, "dummy");
        aspectTranslation(provider, ArcanaAspects.AIR, "aer");
        aspectTranslation(provider, ArcanaAspects.CHAOS, "perditio");
        aspectTranslation(provider, ArcanaAspects.FIRE, "ignis");
        aspectTranslation(provider, ArcanaAspects.WATER, "aqua");
        aspectTranslation(provider, ArcanaAspects.EARTH, "terra");
        aspectTranslation(provider, ArcanaAspects.ORDER, "ordo");
        aspectTranslation(provider, ArcanaAspects.ICE, "gelum");
        aspectTranslation(provider, ArcanaAspects.LIGHT, "lux");
        aspectTranslation(provider, ArcanaAspects.MOVEMENT, "motus");
        aspectTranslation(provider, ArcanaAspects.EXCHANGE, "permutatio");
        aspectTranslation(provider, ArcanaAspects.ENERGY, "potentia");
        aspectTranslation(provider, ArcanaAspects.VACUUM, "vacuos");
        aspectTranslation(provider, ArcanaAspects.LIFE, "victus");
        aspectTranslation(provider, ArcanaAspects.CRYSTAL, "vitreus");
        aspectTranslation(provider, ArcanaAspects.BEAST, "bestia");
        aspectTranslation(provider, ArcanaAspects.PLANT, "herba");
        aspectTranslation(provider, ArcanaAspects.JOURNEY, "iter");
        aspectTranslation(provider, ArcanaAspects.SLIME, "limus");
        aspectTranslation(provider, ArcanaAspects.METAL, "metallum");
        aspectTranslation(provider, ArcanaAspects.DEATH, "mortuus");
        aspectTranslation(provider, ArcanaAspects.DARKNESS, "tenebrae");
        aspectTranslation(provider, ArcanaAspects.IMPRISON, "vinculum");
        aspectTranslation(provider, ArcanaAspects.FLIGHT, "volatus");
        aspectTranslation(provider, ArcanaAspects.ENDER, "alienis");
        aspectTranslation(provider, ArcanaAspects.TREE, "arbor");
        aspectTranslation(provider, ArcanaAspects.FLESH, "corpus");
        aspectTranslation(provider, ArcanaAspects.UNDEAD, "exanimis");
        aspectTranslation(provider, ArcanaAspects.GLUTTONY, "gula");
        aspectTranslation(provider, ArcanaAspects.NETHER, "infernus");
        aspectTranslation(provider, ArcanaAspects.SPIRIT, "spiritus");
        aspectTranslation(provider, ArcanaAspects.PRIDE, "superbia");
        aspectTranslation(provider, ArcanaAspects.MANA, "praecantatio");
        aspectTranslation(provider, ArcanaAspects.TAINT, "vitium");
        aspectTranslation(provider, ArcanaAspects.MIND, "cognitio");
        aspectTranslation(provider, ArcanaAspects.SLOTH, "desidia");
        aspectTranslation(provider, ArcanaAspects.LUST, "luxuria");
        aspectTranslation(provider, ArcanaAspects.SENSES, "sensus");
        aspectTranslation(provider, ArcanaAspects.HUMAN, "humanus");
        aspectTranslation(provider, ArcanaAspects.ENVY, "invidia");
        aspectTranslation(provider, ArcanaAspects.TOOL, "instrumentum");
        aspectTranslation(provider, ArcanaAspects.GREED, "lucrum");
        aspectTranslation(provider, ArcanaAspects.MINING, "perfodio");
        aspectTranslation(provider, ArcanaAspects.CRAFTING, "fabrico");
        aspectTranslation(provider, ArcanaAspects.MACHINE, "machina");
        aspectTranslation(provider, ArcanaAspects.HARVEST, "meto");
        aspectTranslation(provider, ArcanaAspects.SEEDS, "messis");
        aspectTranslation(provider, ArcanaAspects.FABRIC, "pannus");
        aspectTranslation(provider, ArcanaAspects.WEAPON, "telum");
        aspectTranslation(provider, ArcanaAspects.ARMOUR, "tutamen");
        aspectTranslation(provider, ArcanaAspects.WRATH, "ira");
        aspectTranslation(provider, ArcanaAspects.STRENGTH, "fortitudo");
        aspectTranslation(provider, ArcanaAspects.WIND, "ventus");
        aspectTranslation(provider, ArcanaAspects.VENOM, "venenum");
        aspectTranslation(provider, ArcanaAspects.OVERWORLD, "mundus");
        aspectTranslation(provider, ArcanaAspects.AURA, "auram");
        aspectTranslation(provider, ArcanaAspects.ELDRITCH, "vesania");
        aspectTranslation(provider, ArcanaAspects.CREATION, "creatio");
        aspectTranslation(provider, ArcanaAspects.WEATHER, "tempestas");
        aspectTranslation(provider, ArcanaAspects.HUNGER, "fames");
        aspectTranslation(provider, ArcanaAspects.BEGINNING, "primordium");
        aspectTranslation(provider, ArcanaAspects.RADIATION, "radio");
        aspectTranslation(provider, ArcanaAspects.HEAL, "sano");
        aspectTranslation(provider, ArcanaAspects.TIME, "tempus");
        aspectTranslation(provider, ArcanaAspects.STAR, "astrum");
        aspectTranslation(provider, ArcanaAspects.CELESTIAL, "caelum");
        aspectTranslation(provider, ArcanaAspects.MAGNETISM, "magneta");
        aspectTranslation(provider, ArcanaAspects.EQUALITY, "aequalitas");
        aspectTranslation(provider, ArcanaAspects.GLORY, "gloria");
        aspectTranslation(provider, ArcanaAspects.APOCALYPSE, "terminus");
        aspectTranslation(provider, ArcanaAspects.ELECTRICITY, "electrum");
        aspectTranslation(provider, ArcanaAspects.BOOTS, "tabernus");
    }

    private static void aspectTranslation(RegistrateLangProvider provider, Aspect aspect, String value) {
        provider.add(aspect.getDescriptionId(), RegistrateLangProvider.toEnglishName(value));
    }

    /**
     * Returns the sub-key consisting of the given key plus the given index.<br>
     * E.g.,<br>
     *
     * <pre>
     * <code>getSubKey("terminal.fluid_prospector.tier", 0)</code>
     * </pre>
     *
     * returns the <code>String</code>:
     *
     * <pre>
     * <code>
     * "terminal.fluid_prospector.tier.0"</code>
     * </pre>
     *
     * @param key   Base key of the sub-key.
     * @param index Index of the sub-key.
     * @return Sub-key consisting of key and index.
     */
    protected static String getSubKey(String key, int index) {
        return key + "." + index;
    }

    /**
     * Registers multiple values under the same key with a given provider.<br>
     * <br>
     * For example, a cumbersome way to add translations would be the following:<br>
     *
     * <pre>
     * <code>provider.add("terminal.fluid_prospector.tier.0", "radius size 1");
     * provider.add("terminal.fluid_prospector.tier.1", "radius size 2");
     * provider.add("terminal.fluid_prospector.tier.2", "radius size 3");</code>
     * </pre>
     *
     * Instead, <code>multiLang</code> can be used for the same result:
     *
     * <pre>
     * <code>multiLang(provider, "terminal.fluid_prospector.tier", "radius size 1", "radius size 2", "radius size 3");</code>
     * </pre>
     *
     * In situations requiring a large number of generated translations, the
     * following could be used instead, which
     * generates translations for 100 tiers:
     *
     * <pre>
     * <code>multiLang(provider, "terminal.fluid_prospector.tier", IntStream.of(100)
     *                 .map(i -> i + 1)
     *                 .mapToObj(Integer::toString)
     *                 .map(i -> "radius size " + i)
     *                 .toArray(String[]::new));</code>
     * </pre>
     *
     * @param provider The provider to add to.
     * @param key      Base key of the key-value-pairs. The real key for each
     *                 translation will be appended by ".0" for
     *                 the first, ".1" for the second, etc. This ensures that the
     *                 keys are unique.
     * @param values   All translation values.
     */
    protected static void multiLang(RegistrateLangProvider provider, String key, String... values) {
        for (var i = 0; i < values.length; i++) {
            provider.add(getSubKey(key, i), values[i]);
        }
    }

    /**
     * Gets all translation components from a multi lang's sub-keys.<br>
     * E.g., given a multi lang:
     *
     * <pre>
     * <code>multiLang(provider, "terminal.fluid_prospector.tier", "radius size 1", "radius size 2", "radius size 3");</code>
     * </pre>
     *
     * The following code can be used to print out the translations:
     *
     * <pre>
     * <code>for (var component : getMultiLang("terminal.fluid_prospector.tier")) {
     *     System.out.println(component.getString());
     * }</code>
     * </pre>
     *
     * Result:
     *
     * <pre>
     * <code>radius size 1
     * radius size 2
     * radius size 3</code>
     * </pre>
     *
     * @param key Base key of the multi lang. E.g. "terminal.fluid_prospector.tier".
     * @return Returns all translation components from a multi lang's sub-keys
     */
    public static List<MutableComponent> getMultiLang(String key) {
        var outputKeys = new ArrayList<String>();
        var i = 0;
        var next = getSubKey(key, i);
        while (Language.getInstance().has(next)) {
            outputKeys.add(next);
            next = getSubKey(key, ++i);
        }
        return outputKeys.stream().map(Component::translatable).collect(Collectors.toList());
    }

    /**
     * Gets all translation components from a multi lang's sub-keys. Supports
     * additional arguments for the translation
     * components.<br>
     * E.g., given a multi lang:
     *
     * <pre>
     * <code>multiLang(provider, "terminal.fluid_prospector.tier", "radius size 1", "radius size 2", "radius size 3");</code>
     * </pre>
     *
     * The following code can be used to print out the translations:
     *
     * <pre>
     * <code>for (var component : getMultiLang("terminal.fluid_prospector.tier")) {
     *     System.out.println(component.getString());
     * }</code>
     * </pre>
     *
     * Result:
     *
     * <pre>
     * <code>radius size 1
     * radius size 2
     * radius size 3</code>
     * </pre>
     *
     * @param key Base key of the multi lang. E.g. "terminal.fluid_prospector.tier".
     * @return Returns all translation components from a multi lang's sub-keys.
     */
    public static List<MutableComponent> getMultiLang(String key, Object... args) {
        var outputKeys = new ArrayList<String>();
        var i = 0;
        var next = getSubKey(key, i);
        while (Language.getInstance().has(next)) {
            outputKeys.add(next);
            next = getSubKey(key, ++i);
        }
        return outputKeys.stream().map(k -> Component.translatable(k, args)).collect(Collectors.toList());
    }

    /**
     * See {@link #getMultiLang(String)}. If no multiline key is available, get
     * single instead.
     *
     * @param key Base key of the multi lang. E.g. "terminal.fluid_prospector.tier".
     * @return Returns all translation components from a multi lang's sub-keys.
     */
    public static List<MutableComponent> getSingleOrMultiLang(String key) {
        List<MutableComponent> multiLang = getMultiLang(key);

        if (!multiLang.isEmpty()) {
            return multiLang;
        }

        return List.of(Component.translatable(key));
    }

    /**
     * Gets a single translation from a multi lang.
     *
     * @param key   Base key of the multi lang. E.g. "gtceu.gui.overclock.enabled".
     * @param index Index of the single translation. E.g. 3 would return
     *              "gtceu.gui.overclock.enabled.3".
     * @return Returns a single translation from a multi lang.
     */
    public static MutableComponent getFromMultiLang(String key, int index) {
        return Component.translatable(getSubKey(key, index));
    }

    /**
     * Gets a single translation from a multi lang. Supports additional arguments
     * for the translation component.
     *
     * @param key   Base key of the multi lang. E.g. "gtceu.gui.overclock.enabled".
     * @param index Index of the single translation. E.g. 3 would return
     *              "gtceu.gui.overclock.enabled.3".
     * @return Returns a single translation from a multi lang.
     */
    public static MutableComponent getFromMultiLang(String key, int index, Object... args) {
        return Component.translatable(getSubKey(key, index), args);
    }

    /**
     * Adds one key-value-pair to the given lang provider per line in the given
     * multiline (a multiline is a String
     * containing newline characters).<br>
     * Example:
     *
     * <pre>
     * <code>multilineLang(provider, "gtceu.gui.overclock.enabled", "Overclocking Enabled.\nClick to Disable");</code>
     * </pre>
     *
     * This results in the following translations:<br>
     *
     * <pre>
     * <code>"gtceu.gui.overclock.enabled.0": "Overclocking Enabled.",
     * "gtceu.gui.overclock.enabled.1": "Click to Disable",</code>
     * </pre>
     *
     * @param provider  The provider to add to.
     * @param key       Base key of the key-value-pair. The real key for each line
     *                  will be appended by ".0" for the
     *                  first line, ".1" for the second, etc. This ensures that the
     *                  keys are unique.
     * @param multiline The multiline string. It is a multiline because it contains
     *                  at least one newline character '\n'.
     */
    protected static void multilineLang(RegistrateLangProvider provider, String key, String multiline) {
        var lines = multiline.split("\n");
        multiLang(provider, key, lines);
    }

    /**
     * Replace a value in a language provider's mappings
     *
     * @param provider the provider whose mappings should be modified
     * @param key      the key for the value
     * @param value    the value to use in place of the old one
     */
    public static void replace(@NotNull RegistrateLangProvider provider, @NotNull String key,
                               @NotNull String value) {
        try {
            // the regular lang mappings
            Field field = LanguageProvider.class.getDeclaredField("data");
            field.setAccessible(true);
            // noinspection unchecked
            Map<String, String> map = (Map<String, String>) field.get(provider);
            map.put(key, value);

            // upside-down lang mappings
            Field upsideDownField = RegistrateLangProvider.class.getDeclaredField("upsideDown");
            upsideDownField.setAccessible(true);
            // noinspection unchecked
            map = (Map<String, String>) field.get(upsideDownField.get(provider));

            Method toUpsideDown = RegistrateLangProvider.class.getDeclaredMethod("toUpsideDown",
                    String.class);
            toUpsideDown.setAccessible(true);

            map.put(key, (String) toUpsideDown.invoke(provider, value));
        } catch (NoSuchFieldException | NoSuchMethodException | IllegalAccessException |
                 InvocationTargetException e) {
            throw new RuntimeException("Error replacing entry in datagen.", e);
        }
    }
}

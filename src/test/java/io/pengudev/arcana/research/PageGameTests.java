package io.pengudev.arcana.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.research.page.EntityPage;
import io.pengudev.arcana.common.research.page.EntryPages;
import io.pengudev.arcana.common.research.page.ImagePage;
import io.pengudev.arcana.research.arcanum.ArcanumText;
import io.pengudev.arcana.research.arcanum.EntryPage;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.Objects;

/** The {@code arcana:image} and {@code arcana:entity} page types. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class PageGameTests {

    private static final ResourceLocation DIAGRAM = Constants.resource("textures/research/elements_diagram.png");

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static EntryPage read(String json) {
        return EntryPages.read(JsonParser.parseString(json).getAsJsonObject());
    }

    private static EntryPage roundTrip(EntryPage page) {
        return EntryPages.read(JsonParser.parseString(page.serialize().toString()).getAsJsonObject());
    }

    private static boolean refused(String json) {
        try {
            read(json);
            return false;
        } catch (JsonParseException e) {
            return true;
        }
    }

    @GameTest(template = "empty")
    public static void imagePagesReadWhatTheyWrite(GameTestHelper helper) {
        ImagePage full = new ImagePage("diagram", new ArcanumText("Sphere"), DIAGRAM, 4, 8, 96, 120, 256, 256,
                0.5F, new ArcanumText("The primals."));
        checkEquals(helper, full, roundTrip(full), "an image page with everything");

        EntryPage plain = read("""
                {"type": "arcana:image", "image": "arcana:textures/research/journal.png", "width": 16, "height": 16}
                """);
        checkEquals(helper, new ImagePage("", null, Constants.resource("textures/research/journal.png"), 0, 0, 16, 16,
                16, 16, 1, null), plain, "a whole texture by default");
        checkEquals(helper, plain, roundTrip(plain), "an image page with only what it needs");
        JsonObject written = plain.serialize();
        check(helper, !written.has("u") && !written.has("texture_width"), "defaults aren't written");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void imagePagesRefuseBadPictures(GameTestHelper helper) {
        check(helper, refused("""
                {"type": "arcana:image", "image": "arcana:a.png", "width": 106, "height": 10}
                """), "wider than the page");
        check(helper, refused("""
                {"type": "arcana:image", "image": "arcana:a.png", "width": 10, "height": 146}
                """), "taller than the page");
        check(helper, !refused("""
                {"type": "arcana:image", "image": "arcana:a.png", "width": 200, "height": 200, "scale": 0.5}
                """), "a big picture scaled down to fit");
        check(helper, refused("""
                {"type": "arcana:image", "image": "arcana:a.png", "width": 100, "height": 100, "scale": 2}
                """), "a picture scaled up past the page");
        check(helper, refused("""
                {"type": "arcana:image", "image": "arcana:a.png", "width": 10, "height": 10, "scale": 0}
                """), "a scale of 0");
        check(helper, refused("""
                {"type": "arcana:image", "image": "arcana:a.png", "u": 250, "width": 10, "height": 10,
                 "texture_width": 256, "texture_height": 256}
                """), "running off the texture");
        check(helper, refused("""
                {"type": "arcana:image", "image": "not a texture!", "width": 10, "height": 10}
                """), "an invalid texture id");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entityPagesReadWhatTheyWrite(GameTestHelper helper) {
        EntityPage full = new EntityPage("villager", new ArcanumText("Librarian"), new ResourceLocation("villager"),
                "{VillagerData:{profession:\"minecraft:librarian\"}}", 1.5F, 100, false, new ArcanumText("Reads."));
        checkEquals(helper, full, roundTrip(full), "an entity page with everything");

        EntryPage plain = read("""
                {"type": "arcana:entity", "entity": "minecraft:blaze"}
                """);
        checkEquals(helper, new EntityPage("", null, new ResourceLocation("blaze"), "", 1, EntityPage.DEFAULT_HEIGHT,
                true, null), plain, "defaults");
        checkEquals(helper, plain, roundTrip(plain), "an entity page with only what it needs");
        checkEquals(helper, 2, plain.serialize().size(), "only the type and entity are written");

        check(helper, read("""
                {"type": "arcana:entity", "entity": "othermod:not_installed"}
                """) instanceof EntityPage, "another mod's entity loads whether or not it's installed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entityPagesRefuseBadSettings(GameTestHelper helper) {
        check(helper, refused("""
                {"type": "arcana:entity", "entity": "minecraft:blaze", "nbt": "{not nbt"}
                """), "invalid nbt");
        check(helper, refused("""
                {"type": "arcana:entity", "entity": "minecraft:blaze", "scale": 0}
                """), "a scale of 0");
        check(helper, refused("""
                {"type": "arcana:entity", "entity": "minecraft:blaze", "height": 146}
                """), "taller than the page");
        helper.succeed();
    }
}

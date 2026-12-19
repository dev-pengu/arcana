package io.pengudev.arcana.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.corruption.PlayerCorruption;
import io.pengudev.arcana.common.research.KnowledgeImpl;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.event.CorruptionEvent;
import io.pengudev.arcana.module.CorruptionAPI;
import io.pengudev.arcana.server.corruption.CorruptionManager;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/** Corruption, and forbidden knowledge giving it. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CorruptionGameTests {

    private static ServerPlayer player(GameTestHelper helper) {
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
    }

    private static CorruptionAPI corruption() {
        return ArcanaAPI.get().corruption();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static <T> void checkEquals(GameTestHelper helper, T expected, T actual, String what) {
        check(helper, Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static KnowledgeImpl read(String json) {
        return KnowledgeImpl.Unlinked.read(Constants.resource("test"), JsonParser.parseString(json).getAsJsonObject())
                .link(List.of());
    }

    private static boolean refused(String json) {
        try {
            read(json);
            return false;
        } catch (JsonParseException | IllegalStateException e) {
            return true;
        }
    }

    @GameTest(template = "empty")
    public static void forbiddenKnowledgeReadsWhatItWrites(GameTestHelper helper) {
        KnowledgeImpl forbidden = read("""
                {"corruption": {"permanent": 1, "common": 0, "temporary": 5}}
                """);
        check(helper, forbidden.forbidden(), "corruption makes it forbidden");
        checkEquals(helper, Map.of(CorruptionType.PERMANENT, 1, CorruptionType.TEMPORARY, 5), forbidden.corruption(),
                "0s are left out");
        KnowledgeImpl again = KnowledgeImpl.Unlinked.read(forbidden.id(), forbidden.serialize()).link(List.of());
        checkEquals(helper, forbidden.corruption(), again.corruption(), "written and read back");

        KnowledgeImpl plain = read("{}");
        check(helper, !plain.forbidden() && plain.corruption().isEmpty(), "knowledge isn't forbidden by default");
        check(helper, !plain.serialize().has("corruption"), "no corruption isn't written");

        check(helper, refused("""
                {"corruption": {"eternal": 1}}
                """), "an unknown kind");
        check(helper, refused("""
                {"corruption": {"common": -1}}
                """), "a negative amount");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void addRemoveAndSet(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<CorruptionEvent.Changed> events = new ArrayList<>();
        Consumer<CorruptionEvent.Changed> listener = event -> {
            if (event.getEntity() == player) {
                events.add(event);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(listener);
        try {
            checkEquals(helper, 3, corruption().add(player, CorruptionType.COMMON, 3), "added");
            corruption().add(player, CorruptionType.PERMANENT, 2);
            corruption().add(player, CorruptionType.TEMPORARY, 4);
            checkEquals(helper, 9, corruption().total(player), "the total");
            checkEquals(helper, 3, corruption().remove(player, CorruptionType.COMMON, 5), "removed only what was there");
            checkEquals(helper, 0, corruption().get(player, CorruptionType.COMMON), "none left");
            try {
                corruption().remove(player, CorruptionType.PERMANENT, 1);
                helper.fail("permanent corruption was removed");
            } catch (IllegalArgumentException expected) {
                // permanent can't be removed
            }
            corruption().set(player, CorruptionType.PERMANENT, 0);
            checkEquals(helper, 0, corruption().get(player, CorruptionType.PERMANENT), "set clears even permanent");
            corruption().add(player, CorruptionType.COMMON, 0);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        checkEquals(helper, 5, events.size(), "an event per change, none for adding 0");
        CorruptionEvent.Changed first = events.get(0);
        check(helper, first.getType() == CorruptionType.COMMON && first.getBefore() == 0 && first.getAfter() == 3,
                "the first event says what changed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void temporaryWearsOff(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        corruption().add(player, CorruptionType.TEMPORARY, 2);
        corruption().add(player, CorruptionType.COMMON, 1);
        CorruptionManager.decay(player);
        checkEquals(helper, 1, corruption().get(player, CorruptionType.TEMPORARY), "one point wore off");
        CorruptionManager.decay(player);
        CorruptionManager.decay(player);
        checkEquals(helper, 0, corruption().get(player, CorruptionType.TEMPORARY), "and stops at 0");
        checkEquals(helper, 1, corruption().get(player, CorruptionType.COMMON), "common doesn't wear off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unlockingForbiddenKnowledgeCorrupts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var whispers = Objects.requireNonNull(ArcanaAPI.get().knowledge().get(Constants.resource("whispers_beyond")),
                "missing sample knowledge whispers_beyond");
        check(helper, whispers.forbidden(), "the sample is forbidden");
        ArcanaAPI.get().knowledge().forceUnlock(player, whispers);
        checkEquals(helper, 1, corruption().get(player, CorruptionType.PERMANENT), "permanent");
        checkEquals(helper, 2, corruption().get(player, CorruptionType.COMMON), "common");
        checkEquals(helper, 5, corruption().get(player, CorruptionType.TEMPORARY), "temporary");
        ArcanaAPI.get().knowledge().forceUnlock(player, whispers);
        checkEquals(helper, 8, corruption().total(player), "only once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void corruptionSaves(GameTestHelper helper) {
        PlayerCorruption corruption = new PlayerCorruption();
        corruption.set(CorruptionType.PERMANENT, 4);
        corruption.set(CorruptionType.TEMPORARY, 7);
        CompoundTag tag = new CompoundTag();
        corruption.save(tag);
        PlayerCorruption loaded = new PlayerCorruption();
        loaded.load(tag);
        checkEquals(helper, 4, loaded.get(CorruptionType.PERMANENT), "permanent");
        checkEquals(helper, 0, loaded.get(CorruptionType.COMMON), "common");
        checkEquals(helper, 7, loaded.get(CorruptionType.TEMPORARY), "temporary");
        CompoundTag empty = new CompoundTag();
        new PlayerCorruption().save(empty);
        check(helper, empty.isEmpty(), "no corruption saves nothing");
        helper.succeed();
    }
}

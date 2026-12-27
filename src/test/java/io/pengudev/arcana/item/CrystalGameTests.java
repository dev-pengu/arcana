package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.AspectFilter;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.EssentiaPumpBlockEntity;
import io.pengudev.arcana.common.item.CrystalItem;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Aspect crystals: one item holding its aspect, so its id gives none away; filtering essentia to its aspect; tinted in
 * its palette unless it has its own texture.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CrystalGameTests {

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static ItemStack crystal(Aspect aspect) {
        return ArcanaItems.ASPECT_CRYSTAL.get().of(aspect);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theCreativeTabHasACrystalOfEveryAspectButEmptyAndDummy(GameTestHelper helper) {
        List<ItemStack> stacks = ArcanaItems.ASPECT_CRYSTAL.get().creativeTabStacks();
        Set<Aspect> aspects = new HashSet<>();
        stacks.forEach(stack -> aspects.add(CrystalItem.getAspect(stack)));
        Set<Aspect> expected = new HashSet<>();
        ArcanaAPI.get().aspect().getWithoutEmpty().forEach(expected::add);
        check(helper, stacks.size() == expected.size() && aspects.equals(expected), "one per aspect");
        check(helper, !aspects.contains(ArcanaAspects.EMPTY) && !aspects.contains(ArcanaAspects.DUMMY),
                "none for empty or dummy");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCrystalFiltersToItsAspect(GameTestHelper helper) {
        ItemStack fire = crystal(ArcanaAspects.FIRE);
        check(helper, fire.is(CustomTags.ASPECT_CRYSTALS), "in the aspect crystals tag");
        check(helper, AspectFilter.of(fire) == ArcanaAspects.FIRE, "filters to its aspect");
        check(helper, EssentiaPumpBlockEntity.isValidFor(EssentiaPumpBlockEntity.FILTER_SLOT, fire), "a pump takes it");
        check(helper, AspectFilter.of(new ItemStack(ArcanaItems.ASPECT_CRYSTAL.get())) == null,
                "one with no aspect lets any through");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aCrystalWithoutATextureIsTintedInItsPalette(GameTestHelper helper) {
        for (Aspect aspect : List.of(ArcanaAspects.FIRE, ArcanaAspects.AIR, ArcanaAspects.WEATHER)) {
            ItemStack stack = crystal(aspect);
            check(helper, CrystalItem.textureNumber(stack) == 0, "palette model for " + aspect.id());
            for (int layer = 0; layer < CrystalItem.PALETTE_LAYERS; layer++) {
                check(helper, CrystalItem.color(stack, layer) == aspect.colors().get(layer),
                        aspect.id() + " layer " + layer);
            }
            check(helper, CrystalItem.color(stack, CrystalItem.PALETTE_LAYERS) == -1, "no layer past the palette");
        }
        ItemStack vacuum = crystal(ArcanaAspects.VACUUM);
        check(helper, CrystalItem.textureNumber(vacuum) ==
                CrystalItem.aspectsWithOwnTexture().indexOf(ArcanaAspects.VACUUM) + 1 &&
                CrystalItem.textureNumber(vacuum) > 0, "vacuum picks its own texture");
        check(helper, CrystalItem.color(vacuum, 0) == -1, "its own texture is untinted");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itIsNamedAfterItsAspect(GameTestHelper helper) {
        check(helper, crystal(ArcanaAspects.FIRE).getHoverName().getContents() instanceof TranslatableContents named &&
                named.getKey().equals(CrystalItem.NAMED_KEY) && named.getArgs().length == 1,
                "\"<aspect> Crystal\" on the server, where every aspect counts as known");
        helper.succeed();
    }
}

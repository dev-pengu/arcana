package io.pengudev.arcana.research;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.research.ClientScans;
import io.pengudev.arcana.integration.recipeviewer.AspectSource;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;

/** Which aspect sources the recipe viewers show. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class AspectSourceViewerGameTests {

    private static AspectSource sourceOf(GameTestHelper helper, Item item) {
        List<AspectSource> sources = AspectSource.all().stream().filter(source -> source.item().is(item)).toList();
        if (sources.size() != 1) {
            helper.fail("expected one source for " + item + ", got " + sources.size());
        }
        return sources.get(0);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyScannedItemsShowTheirAspects(GameTestHelper helper) {
        // Logs get their aspects from one tag, but each is a source of its own, so scanning one gives nothing
        // away about the others.
        AspectSource oak = sourceOf(helper, Items.OAK_LOG);
        AspectSource spruce = sourceOf(helper, Items.SPRUCE_LOG);
        try {
            ClientScans.apply(Set.of(), true);
            if (oak.isShown() || spruce.isShown()) {
                helper.fail("shown before scanning");
            }
            ClientScans.apply(Set.of(ScanTarget.of(Items.OAK_LOG)), true);
            if (!oak.isShown()) {
                helper.fail("the scanned oak log isn't shown");
            }
            if (spruce.isShown()) {
                helper.fail("the unscanned spruce log is shown");
            }
            if (oak.recipeId().equals(spruce.recipeId())) {
                helper.fail("both logs under one id");
            }
        } finally {
            ClientScans.apply(Set.of(), true);
        }
        helper.succeed();
    }
}

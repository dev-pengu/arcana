package io.pengudev.arcana.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.multiblock.MultiblockAssembly;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.registry.ArcanaMultiblocks;
import io.pengudev.arcana.common.registry.ArcanaWandItems;
import io.pengudev.arcana.common.wand.ArcanaParts;
import io.pengudev.arcana.vis.VisHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.UUID;

/** Clicking a bookshelf with a wand to get an arcanum. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcanumFromBookshelfGameTests {

    private static final BlockPos SHELF = new BlockPos(1, 2, 1);

    private static ItemStack wand() {
        return ArcanaAPI.get().wand().createDevice(ArcanaWandItems.WAND.get(), ArcanaParts.HAWTHORN,
                ArcanaParts.GOLD);
    }

    private static AspectList vis(ItemStack wand) {
        return wand.getCapability(VisHandler.CAPABILITY).resolve().orElseThrow().getVis();
    }

    private static List<ItemEntity> dropped(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(SHELF);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void aWandTurnsABookshelfIntoAnArcanum(GameTestHelper helper) {
        // A new player with no knowledge, and no vis spent
        helper.setBlock(SHELF, Blocks.BOOKSHELF);
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "arcana_test"));
        ItemStack wand = wand();
        AspectList before = vis(wand);
        MultiblockAssembly.assemble(helper.getLevel(), helper.absolutePos(SHELF), player, wand,
                List.of(ArcanaMultiblocks.ARCANUM));

        helper.assertBlockPresent(Blocks.AIR, SHELF);
        List<ItemEntity> dropped = dropped(helper);
        if (dropped.size() != 1 || !dropped.get(0).getItem().is(ArcanaItems.ARCANUM.get()) ||
                dropped.get(0).getItem().getCount() != 1) {
            helper.fail("expected one arcanum and nothing else, got " + dropped.stream()
                    .map(ItemEntity::getItem).toList());
        }
        if (!vis(wand).equals(before)) {
            helper.fail("spent vis: " + before + " -> " + vis(wand));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void onlyAWandOnAVanillaBookshelfMakesOne(GameTestHelper helper) {
        if (!ArcanaMultiblocks.ARCANUM.isActivator(wand()) ||
                ArcanaMultiblocks.ARCANUM.isActivator(new ItemStack(Items.STICK))) {
            helper.fail("only a wand activates it");
        }
        if (!ArcanaMultiblocks.ARCANUM.uses(Blocks.BOOKSHELF.defaultBlockState()) ||
                ArcanaMultiblocks.ARCANUM.uses(Blocks.CHISELED_BOOKSHELF.defaultBlockState())) {
            helper.fail("only a plain bookshelf is used");
        }
        helper.succeed();
    }
}

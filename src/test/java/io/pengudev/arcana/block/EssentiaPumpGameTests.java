package io.pengudev.arcana.block;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.AspectFilter;
import io.pengudev.arcana.common.block.EssentiaPipeBlock;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPumpBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPumpBlockEntity.UpgradeKind;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;

/** Essentia pumps. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class EssentiaPumpGameTests {

    private static final BlockPos SOURCE = new BlockPos(1, 2, 1);
    private static final BlockPos PUMP = SOURCE.above();

    /** Glowstone and sugar stand in for the upgrades until they're decided. */

    private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity found = helper.getBlockEntity(pos);
        if (!type.isInstance(found)) {
            throw new GameTestAssertException("no " + type.getSimpleName() + " at " + pos);
        }
        return type.cast(found);
    }

    private static void placePump(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, ArcanaBlocks.ESSENTIA_PUMP.get().defaultBlockState()
                .setValue(EssentiaPumpBlock.FACING, facing));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void itJoinsOnlyItsFrontAndBack(GameTestHelper helper) {
        helper.setBlock(SOURCE, ArcanaBlocks.JAR.get());
        placePump(helper, PUMP, Direction.UP);
        helper.setBlock(PUMP.above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(PUMP.east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        BlockState pump = helper.getBlockState(PUMP);
        check(helper, EssentiaPipeBlock.isConnected(pump, Direction.DOWN), "joins the jar behind");
        check(helper, EssentiaPipeBlock.isConnected(pump, Direction.UP), "joins the pipe in front");
        check(helper, !EssentiaPipeBlock.isConnected(pump, Direction.EAST), "not the pipe at its side");
        check(helper, !EssentiaPipeBlock.isConnected(helper.getBlockState(PUMP.east()), Direction.WEST),
                "and that pipe doesn't join it");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itPumpsAJarIntoAnotherThroughPipes(GameTestHelper helper) {
        helper.setBlock(SOURCE, ArcanaBlocks.JAR.get());
        placePump(helper, PUMP, Direction.UP);
        helper.setBlock(PUMP.above(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(PUMP.above().east(), ArcanaBlocks.ESSENTIA_PIPE.get());
        helper.setBlock(PUMP.east(), ArcanaBlocks.JAR.get());
        at(helper, SOURCE, JarBlockEntity.class).setContents(ArcanaAspects.FIRE, 3);
        helper.succeedWhen(() -> check(helper, at(helper, SOURCE, JarBlockEntity.class).isEmpty() &&
                at(helper, PUMP.east(), JarBlockEntity.class).getAmount() == 3, "all 3 fire pumped across"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void essentiaOnlyGoesOneWay(GameTestHelper helper) {
        placePump(helper, PUMP, Direction.UP);
        EssentiaPumpBlockEntity pump = at(helper, PUMP, EssentiaPumpBlockEntity.class);
        check(helper, pump.receive(ArcanaAspects.FIRE, 1, Direction.DOWN, false) == 0, "nothing in at the front");
        check(helper, pump.receive(ArcanaAspects.FIRE, 1, Direction.EAST, false) == 0, "nor at the sides");
        check(helper, pump.receive(ArcanaAspects.FIRE, 1, Direction.UP, false) == 1, "only from behind");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void upgradesMakeItFasterAndDrawMore(GameTestHelper helper) {
        placePump(helper, PUMP, Direction.UP);
        EssentiaPumpBlockEntity pump = at(helper, PUMP, EssentiaPumpBlockEntity.class);
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        check(helper, pump.drawAmount() == 1 && pump.drawTicks() == config.pumpTicks, "slow with none");
        check(helper, EssentiaPumpBlockEntity.drawAmount(1) == 2 && EssentiaPumpBlockEntity.drawAmount(2) == 3,
                "each efficiency level draws one more unit");
        check(helper, EssentiaPumpBlockEntity.drawAmount(3) == EssentiaPipeBlockEntity.CAPACITY,
                "level 3 fills a pipe");
        check(helper, UpgradeKind.EFFICIENCY.maxLevel() == 3 && UpgradeKind.SPEED.maxLevel() == 2, "levels");
        check(helper, EssentiaPumpBlockEntity.drawTicks(1) == config.pumpSpeedUpgradeTicks &&
                EssentiaPumpBlockEntity.drawTicks(2) == config.pumpSpeedUpgrade2Ticks, "each speed level");
        ItemStackHandler slots = pump.getInventory();
        check(helper, !slots.isItemValid(EssentiaPumpBlockEntity.FILTER_SLOT, new ItemStack(Items.DIRT)),
                "the filter slot only takes aspect crystals");
        check(helper, !slots.isItemValid(1, new ItemStack(Items.DIRT)), "upgrade slots only take upgrades");
        check(helper, UpgradeKind.EFFICIENCY.levelOf(new ItemStack(Items.DIRT)) == 0, "dirt is no upgrade");
        check(helper, pump.getFilter() == null && AspectFilter.of(new ItemStack(Items.QUARTZ)) == null,
                "with no crystal it lets any aspect through");

        // No upgrade items exist yet: put stand-ins straight in to see it drops what it holds
        slots.setStackInSlot(1, new ItemStack(Items.DIRT));
        slots.setStackInSlot(2, new ItemStack(Items.STONE));
        helper.setBlock(PUMP, Blocks.AIR);
        check(helper, helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(PUMP)).inflate(2)).size() == 2,
                "broken, it drops its upgrades");
        helper.killAllEntities();
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) {
            helper.fail(what);
        }
    }
}

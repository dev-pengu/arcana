package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.ArcaneCraftingTableBlock;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.item.ScribingText;
import io.pengudev.arcana.event.RegisterMultiblocksEvent;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockKey;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.common.Mod;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every mod's multiblocks, registered through {@link RegisterMultiblocksEvent}, Arcana's included.
 * Nothing can be registered after the event.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArcanaMultiblocks {

    private static final Map<ResourceLocation, Multiblock> MULTIBLOCKS = new LinkedHashMap<>();
    private static boolean frozen;

    /** Two tables side by side, clicked with scribing tools. */
    public static final Multiblock RESEARCH_TABLE = new Multiblock(Constants.resource("research_table"),
            List.of(List.of("TT")),
            Map.of('T', MultiblockKey.block(ArcanaBlocks.TABLE)),
            ArcanaItems.SCRIBING_TOOLS,
            () -> ArcanaBlocks.RESEARCH_TABLE.get().getName(),
            ResearchTableBlock::formFromTables,
            ScribingText.TABLE_NEEDS_PAIR::get);

    /** One table, clicked with any casting device that can craft. Costs no vis. */
    public static final Multiblock ARCANE_CRAFTING_TABLE = Multiblock
            .builder(Constants.resource("arcane_crafting_table"))
            .layers(List.of(List.of("T")))
            .key('T', MultiblockKey.block(ArcanaBlocks.TABLE))
            .activator(ArcanaWandItems.WAND, ArcaneCraftingTableBlockEntity::isCraftingDevice)
            .knowledge(Constants.resource("arcane_crafting"))
            .name(() -> ArcanaBlocks.ARCANE_CRAFTING_TABLE.get().getName())
            .former(ArcaneCraftingTableBlock::formFromTable)
            .build();

    /** Vanilla cauldron, clicked with any casting device. Costs no vis. */
    public static final Multiblock CRUCIBLE = Multiblock
            .builder(Constants.resource("crucible"))
            .layers(List.of(List.of("C")))
            .key('C', MultiblockKey.block(() -> Blocks.CAULDRON))
            .activator(ArcanaWandItems.WAND, (stack) -> stack.getItem() instanceof MagicDevice)
            .knowledge(Constants.resource("alchemy"))
            .name(() -> ArcanaBlocks.CRUCIBLE.get().getName())
            .former(CrucibleBlock::formCrucibleFromCauldron)
            .build();

    /**
     * One vanilla bookshelf, clicked with a wand, becomes an arcanum. Costs no vis and needs no knowledge: it's how
     * research begins.
     */
    public static final Multiblock ARCANUM = Multiblock
            .builder(Constants.resource("arcanum"))
            .layers(List.of(List.of("B")))
            .key('B', MultiblockKey.block(() -> Blocks.BOOKSHELF))
            .activator(ArcanaWandItems.WAND)
            .name(() -> ArcanaItems.ARCANUM.get().getDescription())
            .former(ArcanumItem::formFromBookshelf)
            .build();

    @SubscribeEvent
    public static void register(RegisterMultiblocksEvent event) {
        event.register(ARCANUM);
        event.register(RESEARCH_TABLE);
        event.register(ARCANE_CRAFTING_TABLE);
        event.register(CRUCIBLE);
    }

    /** Lets every mod register its multiblocks, then allows no more. Called once, during common setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(new RegisterMultiblocksEvent(ArcanaMultiblocks::add));
        frozen = true;
    }

    private static void add(Multiblock multiblock) {
        if (frozen) {
            throw new IllegalStateException("Multiblocks can only be registered during RegisterMultiblocksEvent");
        }
        if (MULTIBLOCKS.putIfAbsent(multiblock.id(), multiblock) != null) {
            throw new IllegalStateException("Multiblock " + multiblock.id() + " is already registered");
        }
    }

    public static @Nullable Multiblock get(ResourceLocation id) {
        return MULTIBLOCKS.get(id);
    }

    public static Collection<Multiblock> all() {
        return Collections.unmodifiableCollection(MULTIBLOCKS.values());
    }
}

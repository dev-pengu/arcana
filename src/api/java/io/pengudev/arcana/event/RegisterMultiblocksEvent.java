package io.pengudev.arcana.event;

import io.pengudev.arcana.multiblock.Multiblock;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register their
 * {@linkplain Multiblock multiblocks}. It is posted once, during common setup. A registered
 * multiblock is assembled by clicking it with its item, and arcanum {@code arcana:multiblock} pages
 * can show it by its id.
 *
 * <pre>{@code
 * public static final Multiblock ALTAR = new Multiblock(new ResourceLocation("mymod", "altar"),
 *         List.of(List.of("SSS", "S S", "SSS"), List.of("   ", " C ", "   ")),
 *         Map.of('S', MultiblockKey.block(() -> Blocks.STONE_BRICKS),
 *                'C', MultiblockKey.block(MyBlocks.CORE)),
 *         MyItems.WAND, () -> Component.translatable("block.mymod.altar"),
 *         (level, match, clicked, player, wand) -> formAltar(level, match),
 *         () -> Component.translatable("mymod.altar.incomplete"));
 *
 * @SubscribeEvent
 * public static void registerMultiblocks(RegisterMultiblocksEvent event) {
 *     event.register(ALTAR);
 * }
 * }</pre>
 */
public class RegisterMultiblocksEvent extends Event implements IModBusEvent {

    private final Consumer<Multiblock> registry;

    @ApiStatus.Internal
    public RegisterMultiblocksEvent(Consumer<Multiblock> registry) {
        this.registry = registry;
    }

    /**
     * Registers a multiblock.
     *
     * @throws IllegalStateException if a multiblock is already registered with its id
     */
    public void register(Multiblock multiblock) {
        registry.accept(multiblock);
    }
}

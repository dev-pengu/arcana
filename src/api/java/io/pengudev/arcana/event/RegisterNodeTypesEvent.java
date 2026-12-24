package io.pengudev.arcana.event;

import io.pengudev.arcana.node.NodeType;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/**
 * Posted on the mod event bus, on both the client and the server, for mods to register
 * {@linkplain NodeType aura node types}. It is posted once, during common setup.
 *
 * <pre>{@code
 * 
 * public static final NodeType STORMY = new NodeType(new ResourceLocation("mymod", "stormy"),
 *         new ResourceLocation("mymod", "textures/node/stormy_node.png"));
 *
 * @SubscribeEvent
 * public static void registerNodeTypes(RegisterNodeTypesEvent event) {
 *     event.register(STORMY);
 * }
 * }</pre>
 *
 * A registered type generates in the world as its {@link NodeType.Generation} says; one made without a
 * generation never does, except through a biome override in an {@code arcana:aura_node} configured feature.
 */
public class RegisterNodeTypesEvent extends Event implements IModBusEvent {

    private final Consumer<NodeType> types;

    @ApiStatus.Internal
    public RegisterNodeTypesEvent(Consumer<NodeType> types) {
        this.types = types;
    }

    /**
     * Registers a node type.
     *
     * @throws IllegalStateException if a type is already registered with its id
     */
    public void register(NodeType type) {
        types.accept(type);
    }
}

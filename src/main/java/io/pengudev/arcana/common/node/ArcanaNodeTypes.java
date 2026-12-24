package io.pengudev.arcana.common.node;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.node.behaviour.HungryNode;
import io.pengudev.arcana.common.node.behaviour.UnstableNode;
import io.pengudev.arcana.event.RegisterNodeTypesEvent;
import io.pengudev.arcana.node.NodeBehaviour;
import io.pengudev.arcana.node.NodeType;
import io.pengudev.arcana.node.NodeType.Generation;

import net.minecraft.resources.ResourceLocation;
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

@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArcanaNodeTypes {

    private static final ResourceLocation HUM = NodeType.DEFAULT_AMBIENT_SOUND;
    private static final ResourceLocation DARK_HUM = Constants.resource("arcananodesnegative");
    private static final ResourceLocation HUNGRY_HUM = Constants.resource("arcana_hunger_node");

    public static final NodeType NORMAL = type("normal", "normal_node", 0xFFFFFF, HUM, NodeBehaviour.NONE,
            Generation.ordinary(1));
    public static final NodeType ELDRITCH = type("eldritch", "eldritch_node", 0x4A1F5C, DARK_HUM,
            NodeBehaviour.NONE, Generation.special(30));
    public static final NodeType TAINTED = type("tainted", "tainted_node", 0x9A3FB8, DARK_HUM, NodeBehaviour.NONE,
            Generation.special(0));
    public static final NodeType PURE = type("pure", "pure_node", 0xE8FFF6, HUM, NodeBehaviour.NONE,
            Generation.special(30).protect());
    public static final NodeType HUNGRY = type("hungry", "hungry_node", 0x6E1414, HUNGRY_HUM, HungryNode.INSTANCE,
            Generation.special(10));
    // TODO Placeholder texture: unstable nodes have no texture yet, so they use the normal one.
    public static final NodeType UNSTABLE = type("unstable", "normal_node", 0xFFD34A, HUM, UnstableNode.INSTANCE,
            Generation.special(30));

    public static final List<NodeType> ALL = List.of(NORMAL, ELDRITCH, TAINTED, PURE, HUNGRY, UNSTABLE);

    private static final Map<ResourceLocation, NodeType> TYPES = new LinkedHashMap<>();
    private static boolean frozen;

    @SubscribeEvent
    public static void register(RegisterNodeTypesEvent event) {
        ALL.forEach(event::register);
    }

    /** Lets every mod register its node types, then allows no more. Called once, during common setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(new RegisterNodeTypesEvent(type -> {
            if (frozen) {
                throw new IllegalStateException("Node types can only be registered during RegisterNodeTypesEvent");
            }
            if (TYPES.putIfAbsent(type.id(), type) != null) {
                throw new IllegalStateException("Node type " + type.id() + " is already registered");
            }
        }));
        frozen = true;
    }

    public static @Nullable NodeType get(ResourceLocation id) {
        return TYPES.get(id);
    }

    public static Collection<NodeType> all() {
        return Collections.unmodifiableCollection(TYPES.values());
    }

    private static NodeType type(String name, String texture, int color, ResourceLocation ambientSound,
                                 NodeBehaviour behaviour, Generation generation) {
        return new NodeType(Constants.resource(name), Constants.resource("textures/node/" + texture + ".png"),
                color, ambientSound, behaviour, generation);
    }
}

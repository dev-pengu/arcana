package io.pengudev.arcana.common.node;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.node.behaviour.HungryNode;
import io.pengudev.arcana.common.node.behaviour.UnstableNode;
import io.pengudev.arcana.event.RegisterNodeTypesEvent;
import io.pengudev.arcana.node.NodeBehaviour;
import io.pengudev.arcana.node.NodeType;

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

    public static final NodeType NORMAL = type("normal", "normal_node", 0xFFFFFF);
    public static final NodeType SINISTER = type("sinister", "eldritch_node", 0x4A1F5C);
    public static final NodeType TAINTED = type("tainted", "tainted_node", 0x9A3FB8);
    public static final NodeType PURE = type("pure", "pure_node", 0xE8FFF6);
    public static final NodeType HUNGRY = type("hungry", "hungry_node", 0x6E1414, HungryNode.INSTANCE);
    // TODO Placeholder texture: unstable nodes have no texture yet, so they use the normal one.
    public static final NodeType UNSTABLE = type("unstable", "normal_node", 0xFFD34A, UnstableNode.INSTANCE);

    public static final List<NodeType> ALL = List.of(NORMAL, SINISTER, TAINTED, PURE, HUNGRY, UNSTABLE);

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

    private static NodeType type(String name, String texture, int color) {
        return type(name, texture, color, NodeBehaviour.NONE);
    }

    private static NodeType type(String name, String texture, int color, NodeBehaviour behaviour) {
        return new NodeType(Constants.resource(name), Constants.resource("textures/node/" + texture + ".png"),
                color, behaviour);
    }
}

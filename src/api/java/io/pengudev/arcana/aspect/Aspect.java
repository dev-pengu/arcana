package io.pengudev.arcana.aspect;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import org.jetbrains.annotations.Nullable;

/**
 * A magical essence that items, blocks and containers can hold, such as fire, water or ice.
 *
 * <p>
 * Aspects are singletons: each one is registered once through
 * {@link io.pengudev.arcana.module.AspectAPI#register} and is compared by identity.
 *
 * @see PrimalAspect
 * @see CombinationAspect
 * @see TickingAspect
 * @see AspectStack
 */
public interface Aspect {

    /**
     * Serializes an aspect as its registry id, e.g. {@code "arcana:fire"}. Decoding an unknown id,
     * or encoding an unregistered aspect, returns an error result.
     */
    Codec<Aspect> CODEC = ResourceLocation.CODEC.flatXmap(
            id -> {
                Aspect aspect = ArcanaAPI.get().aspect().get(id);
                return aspect != null ? DataResult.success(aspect) : DataResult.error(() -> "Unknown aspect: " + id);
            },
            aspect -> {
                ResourceLocation id = ArcanaAPI.get().aspect().getKey(aspect);
                return id != null ? DataResult.success(id) : DataResult.error(() -> "Unregistered aspect: " + aspect);
            });

    /**
     * The absence of an aspect, used in place of {@code null}, for example by an empty
     * {@link AspectStack}. It is not registered, has a blank description and has no colors.
     */
    Aspect EMPTY = new Aspect() {

        @Override
        public Component getDescription() {
            return Component.empty();
        }

        @Override
        public String getDescriptionId() {
            return "arcana.aspect.empty";
        }

        @Override
        public ColorRange colors() {
            return null;
        }
    };

    /**
     * Returns this aspect's registry id, e.g. {@code "arcana:fire"}, or {@code null} if it has not
     * been registered.
     */
    default @Nullable ResourceLocation id() {
        return ArcanaAPI.get().aspect().getKey(this);
    }

    /**
     * Returns the textures the aspect is drawn with, as given when it was registered.
     *
     * @return its icon and paper icon, or {@code null} if it has not been registered
     */
    default @Nullable AspectTextures textures() {
        return ArcanaAPI.get().aspect().getTextures(this);
    }

    /**
     * Returns the aspect's display name, translated from {@link #getDescriptionId()}.
     *
     * @return the name to show to players
     */
    Component getDescription();

    /**
     * Returns the translation key for the aspect's name, e.g. {@code "aspect.arcana.fire"}.
     *
     * @return the translation key
     */
    String getDescriptionId();

    /**
     * Returns the colors used to render this aspect.
     *
     * @return the aspect's colors, or {@code null} for {@link #EMPTY}
     */
    ColorRange colors();

    /**
     * Returns the form of tainted goo this aspect turns into when wasted. Air, fire, order and chaos rise as gas;
     * earth and water sink as liquid; a combination takes the form most of its primals do. Override it to choose
     * another.
     *
     * @return the goo form; gas by default
     */
    default GooForm gooForm() {
        return GooForm.GAS;
    }
}

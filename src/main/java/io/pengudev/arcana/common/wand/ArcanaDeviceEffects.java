package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.vis.VisDiscount;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceModifiers;
import io.pengudev.arcana.wand.DeviceProperties;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanaDeviceEffects {

    private static final Map<DeviceEffect, String> ENGLISH = new LinkedHashMap<>();

    /** How much of each aspect {@link #NODE_SAFEGUARD} leaves in a node. */
    public static final float NODE_SAFEGUARD_RESERVE = 1;

    // Working

    public static final DeviceEffect AIR_REGEN = regen("air_regen", ArcanaAspects.AIR, "Slowly regenerates Aer");
    public static final DeviceEffect WATER_REGEN = regen("water_regen", ArcanaAspects.WATER, "Slowly regenerates Aqua");
    public static final DeviceEffect FIRE_REGEN = regen("fire_regen", ArcanaAspects.FIRE, "Slowly regenerates Ignis");
    public static final DeviceEffect EARTH_REGEN = regen("earth_regen", ArcanaAspects.EARTH,
            "Slowly regenerates Terra");
    public static final DeviceEffect ORDER_REGEN = regen("order_regen", ArcanaAspects.ORDER, "Slowly regenerates Ordo");
    public static final DeviceEffect CHAOS_REGEN = regen("chaos_regen", ArcanaAspects.CHAOS,
            "Slowly regenerates Perditio");

    public static final DeviceEffect FAST_DRAW = modifier("fast_draw", "Draws vis from nodes faster",
            m -> m.apply(DeviceProperties.DRAW_SPEED, (float) config().mechanicalDrawMultiplier));

    public static final DeviceEffect NODE_SAFEGUARD = modifier("node_safeguard", "Stops drawing before harming nodes",
            m -> m.apply(DeviceProperties.NODE_RESERVE, NODE_SAFEGUARD_RESERVE));

    public static final DeviceEffect GENTLE_DRAW = modifier("gentle_draw", "Harms nodes less",
            m -> m.apply(DeviceProperties.NODE_DAMAGE, (float) config().silverNodeDamageMultiplier));

    public static final DeviceEffect WRENCH = modifier("wrench", "Rotates blocks when used while sneaking",
            m -> m.enable(DeviceProperties.WRENCH));

    public static final DeviceEffect INFINITE_VIS = modifier("infinite_vis", "Infinite vis",
            m -> m.enable(DeviceProperties.INFINITE_VIS));

    public static final DeviceEffect NO_VIS_DRAIN = modifier("no_vis_drain", "Vis is never used up",
            m -> m.enable(DeviceProperties.NO_VIS_DRAIN));

    public static final DeviceEffect MINOR_VIS_DISCOUNT = modifier("minor_vis_discount", "-5% vis cost",
            m -> m.apply(DeviceProperties.VIS_DISCOUNT, discount(config().minorVisDiscount)));

    public static final DeviceEffect VIS_DISCOUNT = modifier("vis_discount", "-10% vis cost",
            m -> m.apply(DeviceProperties.VIS_DISCOUNT, discount(config().visDiscount)));

    public static final DeviceEffect CRAFTING_DISCOUNT = modifier("crafting_discount",
            "Arcane crafting costs less vis",
            m -> m.apply(DeviceProperties.CRAFTING_VIS_DISCOUNT, discount(config().craftingDiscount)));

    public static final DeviceEffect AIR_DISCOUNT = primalDiscount("air_discount", ArcanaAspects.AIR,
            "Costs less Aer");
    public static final DeviceEffect WATER_DISCOUNT = primalDiscount("water_discount", ArcanaAspects.WATER,
            "Costs less Aqua");
    public static final DeviceEffect FIRE_DISCOUNT = primalDiscount("fire_discount", ArcanaAspects.FIRE,
            "Costs less Ignis");
    public static final DeviceEffect EARTH_DISCOUNT = primalDiscount("earth_discount", ArcanaAspects.EARTH,
            "Costs less Terra");
    public static final DeviceEffect ORDER_DISCOUNT = primalDiscount("order_discount", ArcanaAspects.ORDER,
            "Costs less Ordo");
    public static final DeviceEffect CHAOS_DISCOUNT = primalDiscount("chaos_discount", ArcanaAspects.CHAOS,
            "Costs less Perditio");

    // From research

    public static final DeviceEffect DOUBLE_DRAW = modifier("double_draw", "Draws vis from nodes twice as fast",
            Set.of(), m -> m.apply(DeviceProperties.DRAW_SPEED, 2F));

    public static final DeviceEffect TRIPLE_DRAW = modifier("triple_draw", "Draws vis from nodes three times as fast",
            Set.of(Constants.resource("double_draw")), m -> m.apply(DeviceProperties.DRAW_SPEED, 3F));

    public static final DeviceEffect NODE_PRESERVATION = modifier("node_preservation",
            "Stops drawing before harming nodes", Set.of(),
            m -> m.apply(DeviceProperties.NODE_RESERVE, NODE_SAFEGUARD_RESERVE));

    // Placeholders

    // TODO The mechanical core's extras need spell casting, arcane crafting and the focus hotkey.
    public static final DeviceEffect FASTER_CASTING = placeholder("faster_casting", "Casts faster");
    public static final DeviceEffect AUTO_CASTING = placeholder("auto_casting", "Auto casting");
    public static final DeviceEffect AUTO_CRAFTING = placeholder("auto_crafting", "Auto crafting");
    public static final DeviceEffect FOCUS_SWAPPING = placeholder("focus_swapping", "Focus swapping");

    // TODO Warping: behaviour (how much corruption, of which kind, and when) is pending a team decision.
    public static final DeviceEffect WARPING = placeholder("warping", "Warping");

    public static Map<DeviceEffect, String> english() {
        return Collections.unmodifiableMap(ENGLISH);
    }

    private static VisConfig config() {
        return ConfigModules.get(VisConfig.class);
    }

    private static DeviceEffect add(String english, DeviceEffect effect) {
        ENGLISH.put(effect, english);
        return effect;
    }

    private static DeviceEffect placeholder(String name, String english) {
        return add(english, DeviceEffect.placeholder(Constants.resource(name)));
    }

    private static DeviceEffect modifier(String name, String english, Consumer<DeviceModifiers> modify) {
        return modifier(name, english, Set.of(), modify);
    }

    private static DeviceEffect modifier(String name, String english, Set<ResourceLocation> replaces,
                                         Consumer<DeviceModifiers> modify) {
        return add(english, new Modifier(Constants.resource(name), replaces, modify));
    }

    /** Arcana's discounts are additive: they add up with each other. */
    private static VisDiscount discount(double off) {
        return VisDiscount.additive((float) off);
    }

    private static DeviceEffect primalDiscount(String name, PrimalAspect primal, String english) {
        return modifier(name, english,
                m -> m.apply(DeviceProperties.primalDiscount(primal), discount(config().primalDiscount)));
    }

    private static DeviceEffect regen(String name, PrimalAspect aspect, String english) {
        return add(english, new VisRegen(Constants.resource(name), aspect));
    }

    private record Modifier(ResourceLocation id, Set<ResourceLocation> replaces, Consumer<DeviceModifiers> modify)
            implements DeviceEffect {

        @Override
        public void modify(DeviceModifiers modifiers, ItemStack device) {
            modify.accept(modifiers);
        }
    }

    private record VisRegen(ResourceLocation id, PrimalAspect aspect) implements DeviceEffect {

        @Override
        public void inventoryTick(ItemStack device, VisHandler vis, Player holder) {
            VisConfig config = config();
            if (holder.level().getGameTime() % config.deviceRegenTicks != 0) {
                return;
            }
            float limit = (float) (vis.getCapacity(aspect) * config.deviceRegenLimit);
            float missing = limit - vis.getVis(aspect);
            if (missing > 0) {
                vis.insert(aspect, Math.min(1, missing), false);
            }
        }
    }
}

package io.pengudev.arcana.common.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.vis.VisDiscount;
import io.pengudev.arcana.vis.VisDiscounter;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class GogglesItem extends RevealerHelmetItem implements VisDiscounter {

    public static final String WORN_TEXTURE = Constants.MOD_ID + ":textures/item/research_goggles_model.png";

    public GogglesItem(Properties properties) {
        super(properties, WORN_TEXTURE);
    }

    private static float discount() {
        return (float) ConfigModules.get(VisConfig.class).gogglesVisDiscount;
    }

    @Override
    public VisDiscount visDiscount(ItemStack stack, LivingEntity wearer, PrimalAspect primal) {
        return VisDiscount.additive(discount());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        WandText.addVisDiscount(tooltip, discount());
    }
}

package io.pengudev.arcana.common.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.render.MonocleRenderer;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class MonocleItem extends RevealerHelmetItem {

    public static final TagKey<Item> CURIOS_MONOCLE = TagKey.create(Registries.ITEM,
            Constants.resource("curios", "monocle"));

    public static final String WORN_TEXTURE = Constants.MOD_ID + ":textures/item/research_monocle.png";

    public MonocleItem(Properties properties) {
        super(properties, WORN_TEXTURE);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {

            @Override
            public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                              HumanoidModel<?> original) {
                return MonocleRenderer.armorModel(original);
            }
        });
    }
}

package io.pengudev.arcana.common.menu;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaMenus;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CreativeJarMenu extends AbstractContainerMenu {

    public static final int EMPTY_BUTTON = 0;

    @Getter
    private final BlockPos pos;
    private final ContainerLevelAccess access;
    private final @Nullable Block block;

    public CreativeJarMenu(MenuType<?> type, int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        super(type, containerId);
        pos = buf.readBlockPos();
        access = ContainerLevelAccess.NULL;
        block = null;
    }

    public CreativeJarMenu(int containerId, Inventory playerInventory, JarBlockEntity jar) {
        super(ArcanaMenus.CREATIVE_JAR.get(), containerId);
        pos = jar.getBlockPos();
        access = ContainerLevelAccess.create(Objects.requireNonNull(jar.getLevel()), pos);
        block = jar.getBlockState().getBlock();
    }

    public static List<Aspect> choices() {
        List<Aspect> aspects = new ArrayList<>();
        ArcanaAPI.get().aspect().getWithoutEmpty().forEach(aspects::add);
        aspects.sort(Comparator.comparing(aspect -> String.valueOf(aspect.id()), Comparator.naturalOrder()));
        return aspects;
    }

    public static int buttonFor(Aspect aspect) {
        int index = choices().indexOf(aspect);
        return index < 0 ? EMPTY_BUTTON : index + 1;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        List<Aspect> choices = choices();
        if (!player.getAbilities().instabuild || button < 0 || button > choices.size()) {
            return false;
        }
        Aspect chosen = button == EMPTY_BUTTON ? Aspect.EMPTY : choices.get(button - 1);
        access.execute((level, at) -> {
            if (level.getBlockEntity(at) instanceof JarBlockEntity jar) {
                jar.setCreativeAspect(chosen);
            }
        });
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return block == null || stillValid(access, player, block);
    }
}

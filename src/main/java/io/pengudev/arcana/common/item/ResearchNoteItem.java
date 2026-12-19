package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.common.research.puzzle.NotePuzzle;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ResearchNoteItem extends Item {

    public static final String KNOWLEDGE_TAG = "knowledge";
    public static final String PUZZLE_TAG = "puzzle";

    public ResearchNoteItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static @Nullable ResourceLocation knowledge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(KNOWLEDGE_TAG)) {
            return null;
        }
        return ResourceLocation.tryParse(tag.getString(KNOWLEDGE_TAG));
    }

    public static void setKnowledge(ItemStack stack, ResourceLocation knowledge) {
        stack.getOrCreateTag().putString(KNOWLEDGE_TAG, knowledge.toString());
    }

    public static @Nullable NotePuzzle puzzle(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(PUZZLE_TAG, Tag.TAG_COMPOUND)) {
            return null;
        }
        return NotePuzzle.load(tag.getCompound(PUZZLE_TAG));
    }

    public static void setPuzzle(ItemStack stack, NotePuzzle puzzle) {
        stack.getOrCreateTag().put(PUZZLE_TAG, puzzle.save());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation id = knowledge(stack);
        if (id != null) {
            Component name = ResearchNotes.entryName(id, level == null || level.isClientSide);
            tooltip.add(ScribingText.NOTE_FOR.get(name != null ? name : Component.literal(id.toString()))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

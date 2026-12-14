// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.essence;
//
// import io.pengudev.arcana.ArcanaMod;
// import lombok.AccessLevel;
// import lombok.Builder;
// import lombok.Data;
// import lombok.experimental.FieldDefaults;
// import net.minecraft.ChatFormatting;
// import net.minecraft.Util;
// import net.minecraft.network.chat.Component;
// import net.minecraft.resources.ResourceLocation;
//
// import java.util.Locale;
//
//
// @Builder
// @Data
// @FieldDefaults(level = AccessLevel.PRIVATE)
// public class Essence {
//
//   public static Essence EMPTY = new Essence("empty", 0xffffff, ChatFormatting.WHITE, ArcanaMod.rl("invalid"));
//
//   String id;
//   int color;
//   ChatFormatting chatFormatting;
//   ResourceLocation image;
//   Essence[] components;
//
//   public Essence(String id, int color, ChatFormatting chatFormatting, ResourceLocation image, Essence... components) {
//     this.id = id;
//     this.color = color;
//     this.chatFormatting = chatFormatting;
//     this.image = image;
//     this.components = components;
//   }
//
//   public Component getDescription(EssenceStack stack) {
//     return Component.translatable(this.getDescriptionId(stack));
//   }
//
//   public String getDescriptionId(EssenceStack stack) {
//     return Util.makeDescriptionId("essence", ArcanaMod.rl(getRegistryName()));
//   }
//
//   public String getRegistryName() {
//     return this.id;
//   }
//
//   public String getDisplayName() {
//     return capitalizeFully(id);
//   }
//
//   // Same as commons-text's WordUtils.capitalizeFully: every whitespace-separated word is upper case first, lower case after.
//   private static String capitalizeFully(String text) {
//     if (text == null || text.isEmpty()) {
//       return text;
//     }
//     StringBuilder result = new StringBuilder(text.length());
//     boolean startOfWord = true;
//     for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
//       result.append(startOfWord ? Character.toTitleCase(c) : c);
//       startOfWord = Character.isWhitespace(c);
//     }
//     return result.toString();
//   }
//
//   public boolean isPrimal() {
//     return components == null || components.length == 0;
//   }
// }

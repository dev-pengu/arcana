// Temporarily disabled: old code kept for reference until it is ported.
// package io.pengudev.arcana.old.api.registry;
//
// import com.mojang.serialization.Codec;
// import com.mojang.serialization.DataResult;
// import io.pengudev.arcana.ArcanaMod;
// import io.pengudev.arcana.api.wand.WandTriggerEvent;
// import net.minecraft.nbt.IntTag;
// import net.minecraft.nbt.Tag;
// import net.minecraft.network.FriendlyByteBuf;
// import net.minecraft.world.level.block.state.BlockState;
// import org.jetbrains.annotations.Nullable;
//
// import java.util.Optional;
//
// public class WandTriggerRegistry extends ArcanaRegistry<Integer, WandTriggerEvent>{
//
//     public WandTriggerRegistry() {
//         super(ArcanaMod.rl("wand_triggers"));
//     }
//
//     @Nullable
//     public WandTriggerEvent getTriggerForBlockState(BlockState blockState) {
//         return values().stream().filter(event -> blockState.is(event.block())).findFirst().orElse(null);
//     }
//
//     @Override
//     public void writeBuf(WandTriggerEvent value, FriendlyByteBuf buf) {
//         buf.writeBoolean(containsValue(value));
//         if (containsValue(value)) {
//             buf.writeVarInt(getKey(value));
//         }
//     }
//
//     @Override
//     public @Nullable WandTriggerEvent readBuf(FriendlyByteBuf buf) {
//         if (buf.readBoolean()) {
//             return get(buf.readVarInt());
//         }
//         return null;
//     }
//
//     @Override
//     public Tag saveToNBT(WandTriggerEvent value) {
//         if (containsValue(value)) {
//             return IntTag.valueOf(getKey(value));
//         }
//         return IntTag.valueOf(-1);
//     }
//
//     @Override
//     public @Nullable WandTriggerEvent loadFromNBT(Tag tag) {
//         return get(((IntTag) tag).getAsInt());
//     }
//
//     @Override
//     public Codec<WandTriggerEvent> codec() {
//     return Codec.INT.flatXmap(num -> Optional.ofNullable(this.get(num)).map(DataResult::success)
//             .orElseGet(() -> DataResult
//                     .error(() -> "Unknown registry key in " + this.registryName + ": " + num)),
//             obj -> Optional.ofNullable(this.getKey(obj)).map(DataResult::success)
//                     .orElseGet(() -> DataResult.error(
//                             () -> "Unknown registry element in " + this.registryName + ": " + obj)));
//     }
// }
